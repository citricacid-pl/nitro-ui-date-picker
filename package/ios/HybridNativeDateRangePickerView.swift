internal import Foundation
internal import NitroLayout
internal import NitroModules
internal import NitroUIRenderer
internal import UIKit

/// `UICalendarView` that selects a range of days, as a NitroUI view. It sizes itself from the calendar's content.
final class HybridNativeDateRangePickerView: HybridNativeDateRangePickerViewSpec {
  typealias AllowedChildrenType = Never

  let view: RangeCalendarView
  let layoutNode: LayoutNode
  var parentReference: (any HybridViewSpec)?
  var gestureRecognizers: [any HybridGestureRecognizerSpec] = []

  private var listeners: [UUID: any Callback<NativeDateRange, Void>] = [:]

  override init() throws {
    let calendarView = RangeCalendarView()
    view = calendarView
    // Capture the UIKit view, not self: the node holds this closure for its whole life.
    layoutNode = LayoutNode(measure: { width, widthMode, height, heightMode in
      Self.measure(calendarView, width: width, widthMode: widthMode, height: height, heightMode: heightMode)
    })
    try super.init()
    calendarView.onRangePicked = { [weak self] start, end in self?.emit(start, end) }
    calendarView.onTextSizeChanged = { [weak self] in self?.invalidateLayout() }
  }

  // MARK: Props

  var startDate: Double? {
    didSet { view.setRange(start: startDate.map(Self.date), end: endDate.map(Self.date)) }
  }

  var endDate: Double? {
    didSet { view.setRange(start: startDate.map(Self.date), end: endDate.map(Self.date)) }
  }

  var minimumDate: Double? {
    didSet { view.setLimits(minimum: minimumDate.map(Self.date), maximum: maximumDate.map(Self.date)) }
  }

  var maximumDate: Double? {
    didSet { view.setLimits(minimum: minimumDate.map(Self.date), maximum: maximumDate.map(Self.date)) }
  }

  var locale: String? {
    didSet {
      guard locale != oldValue else { return }
      applyCalendar()
    }
  }

  var firstDayOfWeek: Double? {
    didSet {
      guard firstDayOfWeek != oldValue else { return }
      applyCalendar()
    }
  }

  var disabled: Bool = false {
    didSet { view.isEnabled = !disabled }
  }

  var themeVariant: DatePickerThemeVariant? {
    didSet {
      switch themeVariant {
      case .light: view.overrideUserInterfaceStyle = .light
      case .dark: view.overrideUserInterfaceStyle = .dark
      case nil: view.overrideUserInterfaceStyle = .unspecified
      }
    }
  }

  var accentColor: Double? {
    didSet { view.tintColor = accentColor.map(HybridNativeDatePickerView.color(rgba:)) }
  }

  var testID: String? {
    didSet { view.accessibilityIdentifier = testID }
  }

  // Android only.
  var title: String?
  var positiveLabel: String?

  private func applyCalendar() {
    let resolvedLocale = locale.map { Locale(identifier: $0) } ?? .current
    // The locale's own calendar starts the week on its usual day.
    var calendar = locale == nil ? Calendar.current : resolvedLocale.calendar
    calendar.locale = resolvedLocale
    calendar.timeZone = .current
    // JavaScript counts days from 0 (Sunday), Calendar from 1.
    if let firstDayOfWeek, (0...6).contains(firstDayOfWeek) { calendar.firstWeekday = Int(firstDayOfWeek) + 1 }
    view.locale = resolvedLocale
    view.calendar = calendar
    layoutNode.markDirty()
  }

  private static func date(milliseconds: Double) -> Date { Date(timeIntervalSince1970: milliseconds / 1000) }

  // MARK: Events

  func addOnRangePickedListener(listener: any Callback<NativeDateRange, Void>) throws -> ListenerSubscription {
    let id = UUID()
    listeners[id] = listener
    let remove: any Callback<(), Void> = .native { [weak self] in
      self?.listeners.removeValue(forKey: id)
    }
    return ListenerSubscription(remove: remove)
  }

  /// Android only: the calendar is always on screen here, so nothing closes.
  func addOnDismissListener(listener: any Callback<(), Void>) throws -> ListenerSubscription {
    ListenerSubscription(remove: .native {})
  }

  private func emit(_ start: Date, _ end: Date) {
    let range = NativeDateRange(startDate: start.timeIntervalSince1970 * 1000, endDate: end.timeIntervalSince1970 * 1000)
    for listener in Array(listeners.values) {
      do {
        try listener.callSync(range)
      } catch {
        UIErrorHandler.report(error)
      }
    }
  }

  // MARK: Layout

  private static func measure(
    _ view: RangeCalendarView, width: Float, widthMode: NLConstraintMode, height: Float, heightMode: NLConstraintMode
  ) -> NLSize {
    let natural = view.systemLayoutSizeFitting(UIView.layoutFittingCompressedSize)
    var measuredWidth = Float(ceil(natural.width))
    if widthMode == NLMeasureExactly {
      measuredWidth = width
    } else if widthMode == NLMeasureAtMost {
      measuredWidth = min(measuredWidth, width)
    }
    // The height depends on the width: the day cells are square.
    let fitting = view.systemLayoutSizeFitting(
      CGSize(width: CGFloat(measuredWidth), height: UIView.layoutFittingCompressedSize.height),
      withHorizontalFittingPriority: .required, verticalFittingPriority: .fittingSizeLevel)
    var measuredHeight = Float(ceil(fitting.height))
    if heightMode == NLMeasureExactly {
      measuredHeight = height
    } else if heightMode == NLMeasureAtMost {
      measuredHeight = min(measuredHeight, height)
    }
    return NLSize(width: measuredWidth, height: measuredHeight)
  }
}

/// A `UICalendarView` in which the first tap picks the start of a range and the second tap its end.
///
/// UIKit selects single days, any number of days or whole weeks, but has no range selection. So this selects every day
/// between the two, and replaces the selection after each tap.
final class RangeCalendarView: UICalendarView, UICalendarSelectionMultiDateDelegate {
  var onRangePicked: ((Date, Date) -> Void)?
  var onTextSizeChanged: (() -> Void)?

  /// Midnights. While the user has picked only the start, `end` is nil.
  private var start: Date?
  private var end: Date?
  private var minimum: Date?
  private var maximum: Date?
  private var selection: UICalendarSelectionMultiDate?

  init() {
    super.init(frame: .zero)
    // Without decorations the rows need no space for them.
    wantsDateDecorations = false
    let selection = UICalendarSelectionMultiDate(delegate: self)
    self.selection = selection
    selectionBehavior = selection
  }

  required init?(coder: NSCoder) { nil }

  override var calendar: Calendar {
    didSet { showSelection() }
  }

  var isEnabled = true {
    didSet {
      isUserInteractionEnabled = isEnabled
      alpha = isEnabled ? 1 : 0.4
    }
  }

  /// Shows a range from JavaScript. Emits no event.
  func setRange(start newStart: Date?, end newEnd: Date?) {
    let newStart = newStart.map(calendar.startOfDay(for:))
    var newEnd = newStart == nil ? nil : newEnd.map(calendar.startOfDay(for:))
    // Also passes through here when only one of the two props has been set so far.
    if let newStart, let end = newEnd, end < newStart { newEnd = nil }
    // After the user picked a range it comes back as props. The visible month must not jump then.
    guard newStart != start || newEnd != end else { return }
    let startChanged = newStart != start
    start = newStart
    end = newEnd
    showSelection()
    if startChanged { showStartMonth() }
  }

  func setLimits(minimum: Date?, maximum: Date?) {
    var minimum = minimum.map(calendar.startOfDay(for:))
    var maximum = maximum.map(calendar.startOfDay(for:))
    // As UIDatePicker does, ignore both limits when they are the wrong way round.
    if let first = minimum, let last = maximum, first > last {
      minimum = nil
      maximum = nil
    }
    // Limits such as `new Date()` change on every render, but not their days. The visible month must not jump then.
    guard minimum != self.minimum || maximum != self.maximum else { return }
    self.minimum = minimum
    self.maximum = maximum
    let first = minimum ?? .distantPast
    availableDateRange = DateInterval(start: first, end: maximum ?? .distantFuture)
    selection?.updateSelectableDates()
    showStartMonth()
  }

  private func isAvailable(_ day: Date) -> Bool {
    day >= minimum ?? .distantPast && day <= maximum ?? .distantFuture
  }

  private func showStartMonth() {
    guard let start, isAvailable(start) else { return }
    visibleDateComponents = calendar.dateComponents([.calendar, .era, .year, .month], from: start)
  }

  private func showSelection() {
    var days: [DateComponents] = []
    if var day = start {
      let last = min(end ?? day, maximum ?? .distantFuture)
      day = max(day, minimum ?? .distantPast)
      while day <= last {
        days.append(calendar.dateComponents([.calendar, .era, .year, .month, .day], from: day))
        guard let next = calendar.date(byAdding: .day, value: 1, to: day) else { break }
        // Where a day starts at 1 AM because of daylight saving time, the next one must start at midnight again.
        day = calendar.startOfDay(for: next)
      }
    }
    selection?.setSelectedDates(days, animated: false)
  }

  // MARK: UICalendarSelectionMultiDateDelegate

  func multiDateSelection(_ selection: UICalendarSelectionMultiDate, didSelectDate dateComponents: DateComponents) {
    pick(dateComponents)
  }

  /// A tap on a day inside the current range.
  func multiDateSelection(_ selection: UICalendarSelectionMultiDate, didDeselectDate dateComponents: DateComponents) {
    pick(dateComponents)
  }

  func multiDateSelection(_ selection: UICalendarSelectionMultiDate, canSelectDate dateComponents: DateComponents) -> Bool {
    guard let date = calendar.date(from: dateComponents) else { return false }
    return isAvailable(calendar.startOfDay(for: date))
  }

  private func pick(_ dateComponents: DateComponents) {
    guard let date = calendar.date(from: dateComponents) else { return }
    let day = calendar.startOfDay(for: date)
    if let start, end == nil, day >= start {
      end = day
    } else {
      start = day
      end = nil
    }
    showSelection()
    if let start, let end { onRangePicked?(start, end) }
  }

  // MARK: Traits and accessibility

  // Deprecated in iOS 17, but its replacement is not available on iOS 16.
  override func traitCollectionDidChange(_ previousTraitCollection: UITraitCollection?) {
    super.traitCollectionDidChange(previousTraitCollection)
    if previousTraitCollection?.preferredContentSizeCategory != traitCollection.preferredContentSizeCategory {
      onTextSizeChanged?()
    }
  }

  // VoiceOver can activate the days of a calendar that ignores touches. So while disabled, the calendar is a single
  // dimmed element that hides its days and only reads out the range.

  override var isAccessibilityElement: Bool {
    get { !isEnabled || super.isAccessibilityElement }
    set { super.isAccessibilityElement = newValue }
  }

  override var accessibilityValue: String? {
    get { isEnabled ? super.accessibilityValue : formattedRange }
    set { super.accessibilityValue = newValue }
  }

  override var accessibilityTraits: UIAccessibilityTraits {
    get { isEnabled ? super.accessibilityTraits : .notEnabled }
    set { super.accessibilityTraits = newValue }
  }

  private var formattedRange: String? {
    guard let start else { return nil }
    let formatter = DateIntervalFormatter()
    formatter.locale = locale
    formatter.calendar = calendar
    formatter.dateStyle = .long
    formatter.timeStyle = .none
    return formatter.string(from: start, to: end ?? start)
  }
}

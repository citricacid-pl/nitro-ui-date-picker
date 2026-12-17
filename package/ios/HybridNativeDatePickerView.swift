internal import Foundation
internal import NitroLayout
internal import NitroModules
internal import NitroUIRenderer
internal import UIKit

/// `UIDatePicker` as a NitroUI view. It has no children and sizes itself from the picker's intrinsic size.
final class HybridNativeDatePickerView: HybridNativeDatePickerViewSpec {
  typealias AllowedChildrenType = Never

  let view: UIDatePicker
  let layoutNode: LayoutNode
  var parentReference: (any HybridViewSpec)?
  var gestureRecognizers: [any HybridGestureRecognizerSpec] = []

  private var listeners: [UUID: any Callback<NativeDatePickerEvent, Void>] = [:]
  /// The last value from JavaScript or the user.
  private var date: Date

  override init() throws {
    let picker = PickerView()
    picker.datePickerMode = .date
    picker.preferredDatePickerStyle = .automatic
    view = picker
    date = picker.date
    // Capture the UIKit view, not self: the node holds this closure for its whole life.
    layoutNode = LayoutNode(measure: { width, widthMode, height, heightMode in
      Self.measure(picker, width: width, widthMode: widthMode, height: height, heightMode: heightMode)
    })
    try super.init()
    picker.addAction(UIAction { [weak self, weak picker] _ in
      if let picker { self?.date = picker.date }
      self?.emit(.set)
      picker?.checkNaturalSize()
    }, for: .valueChanged)
    // Sent when the popover of the compact style closes, also after a date was picked. The inline style
    // sends it too, when its time editor closes, but the picker itself stays on screen, so that is not a dismissal.
    picker.addAction(UIAction { [weak self, weak picker] _ in
      // The resolved style: `default` is compact in most modes.
      guard picker?.datePickerStyle == .compact else { return }
      self?.emit(.dismissed)
    }, for: .editingDidEnd)
    // The measured size is kept until the node is dirty.
    picker.onNaturalSizeChanged = { [weak self] in self?.invalidateLayout() }
  }

  // MARK: Props

  var mode: DatePickerMode = .date {
    didSet {
      guard mode != oldValue else { return }
      // UIKit throws for a countdown in the compact or inline style, so the wheels come before the mode.
      if mode == .countdown { applyStyle() }
      switch mode {
      case .date: view.datePickerMode = .date
      case .time: view.datePickerMode = .time
      case .datetime: view.datePickerMode = .dateAndTime
      case .countdown: view.datePickerMode = .countDownTimer
      }
      if oldValue == .countdown { applyStyle() }
      // Switching to or from a countdown moves UIKit's date to another day.
      applyLimits()
      view.setDate(date, animated: false)
      applyTextColor()
      layoutNode.markDirty()
    }
  }

  var display: DatePickerDisplay = .default {
    didSet {
      guard display != oldValue else { return }
      applyStyle()
      applyTextColor()
      layoutNode.markDirty()
    }
  }

  /// Android only.
  var design: DatePickerDesign = .default

  /// Whether the picker shows wheels because of its props, not because UIKit chose them for `default`.
  private var showsWheels: Bool { display == .spinner || mode == .countdown }

  private func applyStyle() {
    switch display {
    case _ where showsWheels: view.preferredDatePickerStyle = .wheels
    case .compact: view.preferredDatePickerStyle = .compact
    case .inline: view.preferredDatePickerStyle = .inline
    default: view.preferredDatePickerStyle = .automatic
    }
  }

  var value: Double {
    get { view.date.timeIntervalSince1970 * 1000 }
    set {
      date = Date(timeIntervalSince1970: newValue / 1000)
      guard date != view.date else { return }
      // Programmatic changes do not send .valueChanged, so no event is emitted.
      view.setDate(date, animated: false)
      (view as? PickerView)?.checkNaturalSize()
    }
  }

  var minimumDate: Double? {
    didSet { applyLimits() }
  }

  var maximumDate: Double? {
    didSet { applyLimits() }
  }

  private func applyLimits() {
    view.minimumDate = minimumDate.map { Date(timeIntervalSince1970: $0 / 1000) }
    view.maximumDate = maximumDate.map { Date(timeIntervalSince1970: $0 / 1000) }
  }

  var locale: String? {
    didSet {
      guard locale != oldValue else { return }
      view.locale = locale.map { Locale(identifier: $0) }
      layoutNode.markDirty()
    }
  }

  var minuteInterval: Double = 1 {
    didSet {
      let interval = Int(minuteInterval)
      // UIKit ignores values that are not between 1 and 30 or do not divide 60.
      view.minuteInterval = (1...30).contains(interval) && 60 % interval == 0 ? interval : 1
    }
  }

  var disabled: Bool = false {
    didSet { view.isEnabled = !disabled }
  }

  /// Android only. UIDatePicker takes the clock format from the locale.
  var is24Hour: Bool?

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
    didSet { view.tintColor = accentColor.map(Self.color(rgba:)) }
  }

  var textColor: Double? {
    didSet {
      guard textColor != oldValue else { return }
      applyTextColor()
    }
  }

  var timeZoneName: String? {
    didSet {
      guard timeZoneName != oldValue else { return }
      applyTimeZone()
    }
  }

  var timeZoneOffsetInMinutes: Double? {
    didSet {
      guard timeZoneOffsetInMinutes != oldValue else { return }
      applyTimeZone()
    }
  }

  var testID: String? {
    didSet { view.accessibilityIdentifier = testID }
  }

  // Android only.
  var firstDayOfWeek: Double?
  var title: String?
  var positiveButton: NativeDatePickerButton?
  var negativeButton: NativeDatePickerButton?
  var neutralButton: NativeDatePickerButton?

  /// UIKit has no public API for the color of the wheels, so this sets the same key as React Native's picker.
  private func applyTextColor() {
    // The other styles don't support it: they would mix the color with their own.
    let color = showsWheels ? textColor.map(Self.color(rgba:)) : nil
    guard color != nil || hasTextColor else { return }
    view.setValue(color ?? UIColor.label, forKey: "textColor")
    // Otherwise today's row keeps its own color.
    view.setValue(color == nil, forKey: "highlightsToday")
    hasTextColor = color != nil
  }

  private var hasTextColor = false

  private func applyTimeZone() {
    var timeZone: TimeZone?
    if let timeZoneName {
      timeZone = TimeZone(identifier: timeZoneName)
      if timeZone == nil {
        NSLog("[nitro-ui-date-picker] Unknown time zone \"%@\". Using the device's.", timeZoneName)
      }
    } else if let timeZoneOffsetInMinutes {
      timeZone = TimeZone(secondsFromGMT: Int(timeZoneOffsetInMinutes * 60))
    }
    // A loaded calendar keeps its visible month, and UIKit throws if that month is outside the limits in the new
    // time zone. So the limits are set again after the change.
    view.minimumDate = nil
    view.maximumDate = nil
    view.timeZone = timeZone
    applyLimits()
    layoutNode.markDirty()
  }

  /// Unpacks an unsigned 32-bit 0xRRGGBBAA sRGB number.
  static func color(rgba: Double) -> UIColor {
    let value = UInt32(truncatingIfNeeded: Int64(rgba))
    func channel(_ shift: UInt32) -> CGFloat { CGFloat((value >> shift) & 0xFF) / 255 }
    return UIColor(red: channel(24), green: channel(16), blue: channel(8), alpha: channel(0))
  }

  // MARK: Events

  func addOnPickerEventListener(listener: any Callback<NativeDatePickerEvent, Void>) throws -> ListenerSubscription {
    let id = UUID()
    listeners[id] = listener
    let remove: any Callback<(), Void> = .native { [weak self] in
      self?.listeners.removeValue(forKey: id)
    }
    return ListenerSubscription(remove: remove)
  }

  private func emit(_ type: DatePickerEventType) {
    let utcOffset = Double((view.timeZone ?? .current).secondsFromGMT(for: view.date)) / 60
    let event = NativeDatePickerEvent(type: type, timestamp: value, utcOffset: utcOffset)
    for listener in Array(listeners.values) {
      do {
        try listener.callSync(event)
      } catch {
        UIErrorHandler.report(error)
      }
    }
  }

  // MARK: Layout

  private static func measure(
    _ picker: PickerView, width: Float, widthMode: NLConstraintMode, height: Float, heightMode: NLConstraintMode
  ) -> NLSize {
    let size = picker.naturalSize
    picker.measuredSize = size
    var measuredWidth = Float(size.width)
    var measuredHeight = Float(size.height)
    if widthMode == NLMeasureExactly {
      measuredWidth = width
    } else if widthMode == NLMeasureAtMost {
      measuredWidth = min(measuredWidth, width)
    }
    if heightMode == NLMeasureExactly {
      measuredHeight = height
    } else if heightMode == NLMeasureAtMost {
      measuredHeight = min(measuredHeight, height)
    }
    return NLSize(width: measuredWidth, height: measuredHeight)
  }
}

/// A `UIDatePicker` that reports late size changes and stays disabled for assistive technologies.
///
/// `UIDatePicker` applies some changes to its size late: the locale once it is laid out in a window, and the text size
/// once its own traits change, which can be after `UIContentSizeCategory.didChangeNotification`. Without a new
/// measurement, `compact` clips its text or falls back to a shorter date format.
private final class PickerView: UIDatePicker {
  var onNaturalSizeChanged: (() -> Void)?
  /// The natural size at the last measurement.
  var measuredSize: CGSize?

  /// The size the content needs, in whole points.
  var naturalSize: CGSize {
    var size = intrinsicContentSize
    if size.width == UIView.noIntrinsicMetric || size.height == UIView.noIntrinsicMetric {
      size = sizeThatFits(UIView.layoutFittingCompressedSize)
    }
    return CGSize(width: ceil(size.width), height: ceil(size.height))
  }

  override func layoutSubviews() {
    super.layoutSubviews()
    checkNaturalSize()
  }

  /// Asks for a new measurement if the content needs another size, such as a wider date in `compact`.
  func checkNaturalSize() {
    // The picker's own subviews are laid out after this, and only then does the natural size change.
    DispatchQueue.main.async { [weak self] in
      guard let self, self.window != nil, let measuredSize = self.measuredSize else { return }
      if self.naturalSize != measuredSize { self.onNaturalSizeChanged?() }
    }
  }

  // Deprecated in iOS 17, but its replacement is not available on iOS 16.
  override func traitCollectionDidChange(_ previousTraitCollection: UITraitCollection?) {
    super.traitCollectionDidChange(previousTraitCollection)
    if previousTraitCollection?.preferredContentSizeCategory != traitCollection.preferredContentSizeCategory {
      onNaturalSizeChanged?()
    }
  }

  // MARK: Accessibility

  // A disabled UIDatePicker still reacts to VoiceOver: compact opens its popover and the wheels change the date.
  // While disabled, the picker is a single dimmed element that hides its subviews and only reads out the value.

  override var isAccessibilityElement: Bool {
    get { !isEnabled || super.isAccessibilityElement }
    set { super.isAccessibilityElement = newValue }
  }

  override var accessibilityLabel: String? {
    // UIKit's localized name of the control is on the compact style's content view.
    get { super.accessibilityLabel ?? (isEnabled ? nil : subviews.first?.accessibilityLabel) }
    set { super.accessibilityLabel = newValue }
  }

  override var accessibilityValue: String? {
    get { isEnabled ? super.accessibilityValue : formattedDate }
    set { super.accessibilityValue = newValue }
  }

  override var accessibilityTraits: UIAccessibilityTraits {
    get { isEnabled ? super.accessibilityTraits : .notEnabled }
    set { super.accessibilityTraits = newValue }
  }

  override func accessibilityActivate() -> Bool {
    // Returning true marks the activation as handled, so VoiceOver does not fall back to a tap.
    isEnabled ? super.accessibilityActivate() : true
  }

  override func accessibilityIncrement() {
    if isEnabled { super.accessibilityIncrement() }
  }

  override func accessibilityDecrement() {
    if isEnabled { super.accessibilityDecrement() }
  }

  private var formattedDate: String? {
    if datePickerMode == .countDownTimer {
      let formatter = DateComponentsFormatter()
      formatter.calendar = calendar
      formatter.allowedUnits = [.hour, .minute]
      formatter.unitsStyle = .full
      return formatter.string(from: countDownDuration)
    }
    let formatter = DateFormatter()
    formatter.locale = locale ?? .current
    formatter.calendar = calendar
    formatter.timeZone = timeZone ?? .current
    formatter.dateStyle = datePickerMode == .time ? .none : .long
    formatter.timeStyle = datePickerMode == .date ? .none : .short
    return formatter.string(from: date)
  }
}

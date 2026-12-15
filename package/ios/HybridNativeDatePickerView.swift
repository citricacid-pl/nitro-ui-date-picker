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

  private var listeners: [UUID: any Callback<Double, Void>] = [:]

  override init() throws {
    let picker = PickerView()
    picker.datePickerMode = .date
    picker.preferredDatePickerStyle = .automatic
    view = picker
    // Capture the UIKit view, not self: the node holds this closure for its whole life.
    layoutNode = LayoutNode(measure: { width, widthMode, height, heightMode in
      Self.measure(picker, width: width, widthMode: widthMode, height: height, heightMode: heightMode)
    })
    try super.init()
    picker.addAction(UIAction { [weak self] _ in self?.userChangedValue() }, for: .valueChanged)
    // The measured size is kept until the node is dirty.
    picker.onNaturalSizeChanged = { [weak self] in self?.invalidateLayout() }
  }

  // MARK: Props

  var mode: DatePickerMode = .date {
    didSet {
      guard mode != oldValue else { return }
      switch mode {
      case .date: view.datePickerMode = .date
      case .time: view.datePickerMode = .time
      case .datetime: view.datePickerMode = .dateAndTime
      }
      layoutNode.markDirty()
    }
  }

  var display: DatePickerDisplay = .default {
    didSet {
      guard display != oldValue else { return }
      switch display {
      case .default: view.preferredDatePickerStyle = .automatic
      case .compact: view.preferredDatePickerStyle = .compact
      case .inline: view.preferredDatePickerStyle = .inline
      case .spinner: view.preferredDatePickerStyle = .wheels
      }
      layoutNode.markDirty()
    }
  }

  var value: Double {
    get { view.date.timeIntervalSince1970 * 1000 }
    set {
      let date = Date(timeIntervalSince1970: newValue / 1000)
      guard date != view.date else { return }
      // Programmatic changes do not send .valueChanged, so no event is emitted.
      view.setDate(date, animated: false)
    }
  }

  var minimumDate: Double? {
    didSet { view.minimumDate = minimumDate.map { Date(timeIntervalSince1970: $0 / 1000) } }
  }

  var maximumDate: Double? {
    didSet { view.maximumDate = maximumDate.map { Date(timeIntervalSince1970: $0 / 1000) } }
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

  /// Unpacks an unsigned 32-bit 0xRRGGBBAA sRGB number.
  private static func color(rgba: Double) -> UIColor {
    let value = UInt32(truncatingIfNeeded: Int64(rgba))
    func channel(_ shift: UInt32) -> CGFloat { CGFloat((value >> shift) & 0xFF) / 255 }
    return UIColor(red: channel(24), green: channel(16), blue: channel(8), alpha: channel(0))
  }

  // MARK: Events

  func addOnValueChangedListener(listener: any Callback<Double, Void>) throws -> ListenerSubscription {
    let id = UUID()
    listeners[id] = listener
    let remove: any Callback<(), Void> = .native { [weak self] in
      self?.listeners.removeValue(forKey: id)
    }
    return ListenerSubscription(remove: remove)
  }

  private func userChangedValue() {
    let value = self.value
    for listener in Array(listeners.values) {
      do {
        try listener.callSync(value)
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

  private var formattedDate: String {
    let formatter = DateFormatter()
    formatter.locale = locale ?? .current
    formatter.calendar = calendar
    formatter.timeZone = timeZone ?? .current
    formatter.dateStyle = datePickerMode == .time ? .none : .long
    formatter.timeStyle = datePickerMode == .date ? .none : .short
    return formatter.string(from: date)
  }
}

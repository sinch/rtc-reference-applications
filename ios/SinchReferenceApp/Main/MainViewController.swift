import Combine
import SinchRTC
import UIKit

final class MainViewController: UIViewController {

  @IBOutlet private var userLabel: UILabel! {
    didSet {
      userLabel.text = """
      Logged in as \"\(viewModel.state.username)\"
      Environment: \(viewModel.state.appEnvironment)
      Using \(viewModel.state.communicationKit.toString())
      """
    }
  }

  @IBOutlet private var recipientNameTextField: UITextField! {
    didSet {
      recipientNameTextField.delegate = self

      recipientNameTextField.keyboardType = .default
      recipientNameTextField.returnKeyType = .done
      recipientNameTextField.textContentType = .username
    }
  }

  @IBOutlet private var sipIdentityTextField: UITextField! {
    didSet {
      sipIdentityTextField.delegate = self

      sipIdentityTextField.keyboardType = .default
      sipIdentityTextField.returnKeyType = .done
      sipIdentityTextField.textContentType = .username
    }
  }

  @IBOutlet private var conferenceTextField: UITextField! {
    didSet {
      conferenceTextField.delegate = self

      conferenceTextField.keyboardType = .default
      conferenceTextField.returnKeyType = .done
      conferenceTextField.textContentType = .username
    }
  }

  @IBOutlet private var phoneFieldsGroup: UIStackView!

  @IBOutlet private var phoneTextField: UITextField! {
    didSet {
      phoneTextField.delegate = self

      phoneTextField.keyboardType = .phonePad
      phoneTextField.textContentType = .telephoneNumber
      phoneTextField.text = viewModel.state.recepientPhone
    }
  }

  @IBOutlet private var dialServiceIdTextField: UITextField! {
    didSet {
      dialServiceIdTextField.delegate = self

      dialServiceIdTextField.keyboardType = .default
      dialServiceIdTextField.returnKeyType = .done
      dialServiceIdTextField.autocapitalizationType = .none
      dialServiceIdTextField.text = viewModel.state.dialServiceId
    }
  }

  @IBOutlet private var streamEndpointTextField: UITextField! {
    didSet {
      streamEndpointTextField.delegate = self

      streamEndpointTextField.keyboardType = .URL
      streamEndpointTextField.returnKeyType = .done
      streamEndpointTextField.autocapitalizationType = .none
    }
  }

  @IBOutlet private var voiceRelayEndpointTextField: UITextField! {
    didSet {
      voiceRelayEndpointTextField.delegate = self

      voiceRelayEndpointTextField.keyboardType = .URL
      voiceRelayEndpointTextField.returnKeyType = .done
      voiceRelayEndpointTextField.autocapitalizationType = .none
    }
  }

  @IBOutlet private var dialOptionsJSONTextField: UITextField! {
    didSet {
      dialOptionsJSONTextField.delegate = self

      dialOptionsJSONTextField.keyboardType = .default
      dialOptionsJSONTextField.returnKeyType = .done
      dialOptionsJSONTextField.autocapitalizationType = .none
    }
  }

  @IBOutlet private var callButton: UIButton! {
    didSet {
      callButton.setup(with: .call)
    }
  }

  @IBOutlet private var versionLabel: UILabel! {
    didSet {
      versionLabel.text = viewModel.sdkVersion
    }
  }

  @IBOutlet private var backgroundView: UIView! {
    didSet {
      let backgroundTapGesture = UITapGestureRecognizer(target: self, action: #selector(hideKeyboard))
      backgroundTapGesture.cancelsTouchesInView = false
      backgroundView.addGestureRecognizer(backgroundTapGesture)
    }
  }

  @IBOutlet private var fieldsStackView: UIStackView!

  var viewModel: MainViewModel!

  weak var navigator: NavigationDelegate?

  private var cancellableBag = Set<AnyCancellable>()

  override func viewDidLoad() {
    super.viewDidLoad()

    fieldsStackView.setCustomSpacing(12, after: userLabel)

    assignTextUpdate()

    viewModel.$state.map(\.status)
      .removeDuplicates()
      .filter { $0 != .none }
      .receive(on: DispatchQueue.main)
      .sink { [weak self] status in
        guard let self = self else { return }

        switch status {
          case .error(let message):
            self.prepareErrorAlert(with: message)
          case .call(let call, let type):
            let destination: Navigation = type == .video ? .videoCall(call) : .audioCall(call, type)
            self.navigator?.navigate(to: destination)
          case .logout:
            self.view.endEditing(true)
            self.dismiss(animated: true)
          case .none:
            break
        }
      }
      .store(in: &cancellableBag)
  }

  private func assignTextUpdate() {
    configureTextDidChange(for: recipientNameTextField) { [weak self] text in
      self?.viewModel.set(.recepientName(text))
    }

    configureTextDidChange(for: sipIdentityTextField) { [weak self] text in
      self?.viewModel.set(.sipIdentity(text))
    }

    configureTextDidChange(for: conferenceTextField) { [weak self] text in
      self?.viewModel.set(.conferenceId(text))
    }

    configureTextDidChange(for: phoneTextField) { [weak self] text in
      self?.viewModel.set(.recepientPhone(text))
    }

    configureTextDidChange(for: dialServiceIdTextField) { [weak self] text in
      self?.viewModel.set(.dialServiceId(text))
    }

    configureTextDidChange(for: streamEndpointTextField) { [weak self] text in
      self?.viewModel.set(.streamEndpoint(text))
    }

    configureTextDidChange(for: voiceRelayEndpointTextField) { [weak self] text in
      self?.viewModel.set(.voiceRelayEndpoint(text))
    }

    configureTextDidChange(for: dialOptionsJSONTextField) { [weak self] text in
      self?.viewModel.set(.dialOptionsJSON(text))
    }
  }

  private func configureTextDidChange(for textField: UITextField, handler: @escaping ((String) -> Void)) {
    NotificationCenter.default.publisher(for: UITextField.textDidChangeNotification,
                                         object: textField)
      .compactMap { ($0.object as? UITextField)?.text }
      .debounce(for: .milliseconds(300), scheduler: DispatchQueue.main)
      .removeDuplicates()
      .receive(on: DispatchQueue.main)
      .sink { handler($0) }
      .store(in: &cancellableBag)
  }

  @IBAction private func call(_ sender: Any) {
    prepareActionSheet(title: "Choose a call type",
                       message: "Create a new call with:",
                       actions: callTypeActions())
  }

  private func callTypeActions() -> [UIAlertAction] {
    let audioCall: CallType? = !viewModel.state.recepientName.isEmpty ? .audio : nil
    let videoCall: CallType? = !viewModel.state.recepientName.isEmpty ? .video : nil
    let phoneCall: CallType? = !viewModel.state.recepientPhone.isEmpty && !viewModel.state.cli.isEmpty ? .phone : nil
    let dialCall: CallType? = !viewModel.state.recepientPhone.isEmpty ? .dialPhone : nil
    let sipCall: CallType? = !viewModel.state.sipIdentity.isEmpty ? .sip : nil
    let sipDialCall: CallType? = !viewModel.state.sipIdentity.isEmpty ? .dialSip : nil
    let streamDialCall: CallType? = !viewModel.state.streamEndpoint.isEmpty ? .dialStream : nil
    let voiceRelayDialCall: CallType? = !viewModel.state.voiceRelayEndpoint.isEmpty ? .dialVoiceRelay : nil
    let conferenceCall: CallType? = !viewModel.state.conferenceId.isEmpty ? .conference : nil

    var actions: [UIAlertAction] = [audioCall,
                                    videoCall,
                                    conferenceCall,
                                    phoneCall,
                                    dialCall,
                                    sipCall,
                                    sipDialCall,
                                    streamDialCall,
                                    voiceRelayDialCall]
      .compactMap { $0 }
      .map { type in
        let title: String

        switch type {
          case .audio: title = "Audio App-to-App"
          case .video: title = "Video App-to-App"
          case .sip: title = "SIP Call"
          case .dialSip: title = "SIP Dial"
          case .dialStream: title = "Stream Dial"
          case .dialVoiceRelay: title = "Voice Relay Dial"
          case .conference: title = "Conference Call"
          case .phone: title = "Phone Call"
          case .dialPhone: title = "Phone Dial"
        }

        return UIAlertAction(title: title, style: .default) { [weak self] _ in
          guard let self = self else { return }

          self.viewModel.call(for: type)
        }
      }

    actions.append(UIAlertAction(title: "Cancel", style: .cancel))

    return actions
  }

  @IBAction private func logout(_ sender: Any) {
    viewModel.logout()
  }

  override func viewDidDisappear(_ animated: Bool) {
    super.viewDidDisappear(animated)

    viewModel.logout()
  }

  @objc private func hideKeyboard() {
    view.endEditing(true)
  }
}

extension MainViewController: UITextFieldDelegate {

  func textFieldShouldReturn(_ textField: UITextField) -> Bool {
    textField.resignFirstResponder()

    return true
  }
}

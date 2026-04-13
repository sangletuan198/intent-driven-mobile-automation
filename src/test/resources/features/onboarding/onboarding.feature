@onb
Feature: Onboarding flows

  Background:
    When User executes goal "prepare onboarding in english"

  # ── E2E Regression ────────────────────────────────────────────────────────

  @sheet_ob_happy_flow @tc_ui_023 @case_ob_happy_flow_tc_ui_023 @ntb @smoke
  Scenario Outline: Test Onboarding with Phone No (New Account - NTB)
    When User executes goal "complete onboarding registration using file <testdata.csv>"
    Then User achieves goal "confirm onboarding registration succeeds using file <testdata.csv>"

    Examples:
      | testdata.csv                  |
      | onboarding-ntb_01_success.csv |

  # ── Rule: Phone Number & OTP Verification ────────────────────────────────

  Rule: Phone Number & OTP Verification

    # Curated manual import:
    # - Kiểm tra màn hình 'Let's set you up'
    @sheet_ob_ui_check @tc_ui_005 @regression
    Scenario: Verify Get Started screen displays correctly
      Then User achieves goal "confirm onboarding get started is visible"

    # Curated manual import:
    # - Kiểm tra màn hình 'Phone number'
    @sheet_ob_ui_check @tc_ui_006 @regression
    Scenario: Verify Phone Number screen displays correctly
      Then User achieves goal "confirm onboarding phone number is visible"

    # Curated manual import:
    # - Kiểm tra nhập số điện thoại với khoảng trống ở giữa
    # - Kiểm tra nhập số điện thoại có khoảng trống đầu và cuối
    # - Kiểm tra nhập sai định dạng số điện thoại
    # - Kiểm tra nhập số điện thoại với chữ cái
    # - Kiểm tra màn hình Invalid input Phone number
    @sheet_ob_validate_input @sheet_ob_ui_check @tc_ui_006 @tc_ui_007 @tc_ui_009 @tc_ui_010 @case_ob_validate_input_tc_ui_006 @case_ob_validate_input_tc_ui_007 @case_ob_validate_input_tc_ui_009 @case_ob_validate_input_tc_ui_010 @case_ob_ui_check_tc_ui_007 @cross
    Scenario: Verify invalid phone number error message
      Then User achieves goal "confirm onboarding invalid phone shows error"

    # Curated manual import:
    # - Kiểm tra màn hình 'Verify your number'
    @sheet_ob_ui_check @tc_ui_010 @regression
    Scenario: Verify Verify Your Number popup displays correctly
      Then User achieves goal "confirm onboarding verify-your-number prompt is visible"

    # Curated manual import:
    # - Kiểm tra pop-up 'Phone number already exist'
    # Curated manual import:
    # - Kiểm tra số điện thoại đã onboarding thành công trước đó
    @sheet_ob_ui_check @sheet_ob_validate_input @tc_ui_008 @tc_ui_014 @case_ob_ui_check_tc_ui_008 @case_ob_validate_input_tc_ui_014 @cross
    Scenario: Verify Phone number already exist popup displays correctly
      Then User achieves goal "confirm onboarding existing-phone prompt is visible"

    # Curated manual import:
    # - Kiểm tra màn hình 'Terms & Conditions'  (SB Onboarding)
    # - Kiểm tra màn hình 'Terms and conditions'
    @sheet_ob_ui_check @tc_ui_004 @tc_ui_009 @case_ob_ui_check_tc_ui_004 @case_ob_ui_check_tc_ui_009 @tc_ui_005 @tc_ui_006 @smoke
    Scenario: Verify Terms and Conditions bottom sheet displays correctly
      Then User achieves goal "confirm onboarding terms sheet is visible"

    # Curated manual import:
    # - Kiểm tra màn hình 'SMS message'
    @sheet_ob_ui_check @tc_ui_011 @case_ob_ui_check_tc_ui_011 @tc_ui_005 @tc_ui_006 @tc_ui_010 @smoke
    Scenario: Verify SMS message screen displays correctly
      Then User achieves goal "confirm onboarding sms handoff is visible"

    # Curated manual import:
    # - Kiểm tra màn hình 'Verify your identity'
    # - Kiểm tra màn hình 'Verified!!'
    # - Kiểm tra Function các button trong màn hình 'Verified!!'
    @sheet_ob_ui_check @sheet_ob_function_logic_cac_man @tc_ui_006 @tc_ui_012 @tc_ui_014 @case_ob_function_logic_cac_man_tc_ui_006 @case_ob_ui_check_tc_ui_012 @case_ob_ui_check_tc_ui_014 @tc_ui_005 @tc_ui_010 @smoke
    Scenario: Verify Verified screen and Identity Verification screen flow
      Then User achieves goal "confirm onboarding phone verification reaches identity verification"

    # Curated manual import:
    # - Kiểm tra màn hình 'Not verified!!'
    # Intent: complete_phone_verification_unsuccessfully — dismissSmsScreenOrWait() → SB 30s timeout
    @sheet_ob_ui_check @tc_ui_013 @case_ob_ui_check_tc_ui_013 @cross
    Scenario: Verify Not Verified screen displays correctly
      Then User achieves goal "confirm onboarding not-verified state is visible"
      
  # ── Rule: VneID / Citizen ID Linking ─────────────────────────────────────

  Rule: VneID / Citizen ID Linking

    Background:
      When User executes goal "prepare onboarding identity-link stage"

    # Curated manual import:
    # - Kiểm tra màn hình 'Link with VneID'
    # - Kiểm tra nhập CitizenID hợp lệ 12 số (1 cif)
    # - Kiểm tra nhập CitizenID hợp lệ 12 số (có  2 cif)
    @sheet_ob_ui_check @sheet_ob_validate_input @tc_ui_015 @case_ob_ui_check_tc_ui_015 @case_ob_validate_input_tc_ui_015 @cross
    Scenario: TC_UI_015 Verify Link with VneID screen displays correctly
      Then User achieves goal "confirm onboarding identity-link screen is ready"

    # Curated manual import:
    # - Kiểm tra màn hình Error CitizenID
    # - Kiểm tra nhập CitizenID > 12 số
    # - Kiểm tra nhập CitizenID < 12 số
    # - Kiểm tra nhập CitizenID với ký tự đặc biệt
    # - Kiểm tra nhập CitizenID với khoảng trống ở giữa
    # - Kiểm tra nhập CitizenID với khoảng trống ở đầu và cuối
    @sheet_ob_validate_input @tc_ui_016 @tc_ui_017 @tc_ui_018 @tc_ui_020 @tc_ui_023 @tc_ui_025 @tc_ui_026 @case_ob_validate_input_tc_ui_016 @case_ob_validate_input_tc_ui_017 @case_ob_validate_input_tc_ui_018 @case_ob_validate_input_tc_ui_020 @case_ob_validate_input_tc_ui_023 @case_ob_validate_input_tc_ui_025 @case_ob_validate_input_tc_ui_026 @cross
    Scenario: TC_UI_016 Verify Error CitizenID on Link with VneID screen
      Then User achieves goal "confirm onboarding invalid citizen id shows error"

    # Curated manual import:
    # - Kiểm tra Pop-up Existing CitizenID
    # - Kiểm tra Alert modal 'Please visit branch'
    # - Kiểm tra Alert modal 'Something's not right'
    # - Kiểm tra Alert modal 'Something went wrong'
    @sheet_ob_ui_check @tc_ui_017 @tc_ui_018 @tc_ui_019 @tc_ui_020 @case_ob_ui_check_tc_ui_017 @case_ob_ui_check_tc_ui_018 @case_ob_ui_check_tc_ui_019 @case_ob_ui_check_tc_ui_020 @wip @cross
    Scenario Outline: TC_UI_017-020 Verify Link with VNeID error popups
      Then User achieves goal "confirm onboarding identity-link response <popup_type> using file <csv_file>"

      Examples:
        | csv_file                        | popup_type                |
        | onboarding_017_existing_cid.csv | Citizen ID already linked |
        | onboarding_018_multi_cif.csv    | Please visit branch       |
        | onboarding_019_mismatch_cid.csv | Something's not right     |
        | onboarding_020_locked_cid.csv   | Something went wrong      |

    # Curated manual import:
    # - Kiểm tra pop-up 'You're being redirected to VneID'
    # - Kiểm tra màn hình app 'VNeID'
    @sheet_ob_ui_check @tc_ui_021 @tc_ui_022 @case_ob_ui_check_tc_ui_021 @case_ob_ui_check_tc_ui_022 @wip @smoke
    Scenario: TC_UI_021_022 Verify redirected to VNeID popup and VNeID app screen
      Then User achieves goal "complete onboarding redirect handoff to vneid using file onboarding_021_vneid_cid.csv"

  # ── Rule: Face Recognition ───────────────────────────────────────────────

  Rule: Face Recognition

    Background:
      When User executes goal "prepare onboarding face-scan stage using file onboarding-ntb_01_success.csv"

    @sheet_ob_happy_flow @tc_ui_023 @case_ob_happy_flow_tc_ui_023 @ntb @smoke
    Scenario: TC_UI_023 - Onboarding new account success (NTB) with VNeID precondition
      Then User achieves goal "complete onboarding from face-scan stage using file onboarding-ntb_01_success.csv"

  # ── Rule: Imported Manual Cases Curated To Runtime Intents ───────────────

  Rule: Imported Manual Cases

    # Curated manual import:
    # - Kiểm tra người dùng NTB Onboarding thất bại khi tắt kết nối mạng (5G/Wifi)
    @sheet_ob_unhappy_flow @tc_ui_004 @case_ob_unhappy_flow_tc_ui_004 @manual_import @onboarding @full
    Scenario: Imported - Onboarding remains stable when network is weak during the flow
      Then User achieves goal "ux onboarding stable under poor wifi profile"

    # Curated manual import:
    # - Kiểm tra người dùng không thể tiếp tục Onboarding  sau khi tắt app và mở lại app
    @sheet_ob_unhappy_flow @tc_ui_005 @case_ob_unhappy_flow_tc_ui_005 @manual_import @onboarding @full
    Scenario: Imported - Restarting the app from phone number screen returns to pre-login
      Then User achieves goal "ux onboarding restart app from phone number screen returns to pre-login"

    # Curated manual import:
    # - Kiểm tra luồng xác minh số điện thoại thất bại khi gửi tin nhắn không có sim
    @sheet_ob_unhappy_flow @tc_ui_007 @case_ob_unhappy_flow_tc_ui_007 @manual_import @onboarding @full
    Scenario: Imported - SMS verification handoff appears when device cannot send SMS
      Then User achieves goal "confirm onboarding sms handoff is visible"

    # Curated manual import:
    # - Kiểm tra luồng xác minh số điện thoại khi sim hết tiền
    # Intent: complete_phone_verification_unsuccessfully — dismissSmsScreenOrWait() → SB 30s timeout
    @sheet_ob_unhappy_flow @tc_ui_009 @case_ob_unhappy_flow_tc_ui_009 @manual_import @onboarding @full
    Scenario: Imported - Phone verification can land in not verified state
      Then User achieves goal "confirm onboarding not-verified state is visible"

    # Curated manual import:
    # - Kiểm tra Onboarding với thiết bị Tablet không có sim
    @sheet_ob_unhappy_flow @manual_import @onboarding @full
    Scenario: Imported - Onboarding on a device without SIM still reaches the SMS handoff state
      Then User achieves goal "confirm onboarding sms handoff is visible"

    # Curated manual import:
    # - Kiểm tra hệ thống xử lý timeout 3 phút ở màn Gửi tin nhắn SMS banking
    @sheet_ob_unhappy_flow @tc_ui_018 @case_ob_unhappy_flow_tc_ui_018 @manual_import @onboarding @full
    Scenario: Imported - SMS verification timeout keeps the SMS handoff screen visible
      Then User achieves goal "confirm onboarding sms handoff is visible"

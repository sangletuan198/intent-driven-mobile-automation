@pre_login
Feature: Pre-login flows

  # Manual import curated:
  # - TC_PL_01: Verify Splash Screen hiển thị khi mở app
  # - TC_UI_9: validation entry path to onboarding get-started
  @sheet_pre_login_happyflow @sheet_pre_login_validation @tc_pl_01 @tc_ui_9 @case_pre_login_happyflow_tc_pl_01 @case_pre_login_validation_tc_ui_9 @manual_import @smoke
  Scenario: Verify app launch reaches the onboarding get started entry point
    Then User achieves goal "confirm onboarding get started is visible"

  # Manual import curated:
  # - TC_PL_05: User đăng nhập thành công với VNeID
  @sheet_pre_login_happyflow @tc_pl_05 @case_pre_login_happyflow_tc_pl_05 @tc_pl_02 @tc_pl_03 @tc_pl_04 @tc_ui_1 @tc_ui_21 @case_pre_login_happyflow_tc_pl_02 @case_pre_login_happyflow_tc_pl_03 @case_pre_login_happyflow_tc_pl_04 @case_pre_login_ui_check_tc_ui_1 @case_pre_login_ui_check_tc_ui_21 @case_pre_login_validation_tc_ui_1 @manual_import @smoke
  Scenario: Verify pre-login VNeID login screen can be opened from the login flow
    Then User achieves goal "confirm pre-login vneid login screen is visible"

  # Manual import curated:
  # - TC_UI_1: Verify Pre-login screen UI đúng với design
  # - Verify Splash Screen hiển thị khi mở app
  # - Verify màn hình Pre-Login hiển thị với khách hàng cũ
  # - Verify màn hình Pre-Login hiển thị với khách hàng mới
  # - TC_PL_04: User đăng nhập thành công với biometric
  # - TC_PL_03: Verify popup hiển thị khi biometric chưa enable
  # - TC_UI_21: Verify Biometric overlay hiển thị
  @sheet_pre_login_happyflow @sheet_pre_login_ui_check @sheet_pre_login_unhappyflow @tc_pl_02 @tc_pl_03 @tc_pl_04 @tc_ui_1 @tc_ui_21 @case_pre_login_happyflow_tc_pl_02 @case_pre_login_happyflow_tc_pl_03 @case_pre_login_happyflow_tc_pl_04 @case_pre_login_ui_check_tc_ui_1 @case_pre_login_ui_check_tc_ui_21 @case_pre_login_unhappyflow_tc_pl_03 @manual_import @regression
  Scenario: Verify that display UI Pre-Login with a customer
    Then User achieves goal "confirm pre-login home is visible"

  # Manual import curated:
  # - TC_UI_1 (Pre_Login_Validation): Kiểm tra Button "Login now"
  @sheet_pre_login_validation @tc_ui_1 @case_pre_login_validation_tc_ui_1 @manual_import @regression
  Scenario: Verify Login Now button opens the pre-login login options sheet
    Then User achieves goal "confirm pre-login login options are visible"

@pre_login @contact_us
Feature: Pre-login Contact Us

  Background:
    When User executes goal "prepare pre-login contact us screen"

  Rule: Display information

    # TC_UI_3: Verify "Contact us" screen hiển thị đầy đủ các option
    # Curated manual import:
    # - TC_PL_07: Verify màn hình contact us hiển thị
    # - TC_PL_04: Verify error khi không thể truy xuất dữ liệu Contact Us
    @sheet_pre_login_happyflow @sheet_pre_login_ui_check @sheet_pre_login_validation @sheet_pre_login_unhappyflow @tc_pl_07 @tc_pl_04 @tc_ui_2 @tc_ui_3 @case_pre_login_happyflow_tc_pl_07 @case_pre_login_ui_check_tc_ui_3 @case_pre_login_validation_tc_ui_2 @case_pre_login_unhappyflow_tc_pl_04 @manual_import @regression
    Scenario: Verify user can open Contact Us screen from pre-login
      Then User achieves goal "confirm contact us actions are visible"

    # TC_UI_4: Verify SĐT hiển thị đúng "1800 6166"
    # TC_UI_7: Verify email hiển thị đúng "callcenter@samplebank.vn"
    # TC_UI_13: Verify địa chỉ trụ sở hiển thị đầy đủ
    @sheet_pre_login_ui_check @tc_ui_3 @tc_ui_4 @tc_ui_7 @tc_ui_13 @case_pre_login_ui_check_tc_ui_4 @case_pre_login_ui_check_tc_ui_7 @case_pre_login_ui_check_tc_ui_13 @smoke
    Scenario: Verify Contact Us displays correct contact information
      Then User achieves goal "confirm contact us details are visible"


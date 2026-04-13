@pre_login @faqs
Feature: Faqs-flows

  Background:
    When User executes goal "prepare pre-login faqs screen"

  Rule: FAQs display

    # Curated manual import:
    # - TC_PL_08: Verify màn hình FAQ's
    # - TC_UI_16: Verify "FAQ's" screen
    # - TC_PL_08: Verify error khi màn hình FAQ's không hiển thị
    # - TC_PL_15: FAQ API lỗi
    @sheet_pre_login_happyflow @sheet_pre_login_ui_check @sheet_pre_login_validation @sheet_pre_login_unhappyflow @tc_pl_08 @tc_pl_15 @tc_ui_3 @tc_ui_16 @tc_faqs_ui_display @case_pre_login_happyflow_tc_pl_08 @case_pre_login_ui_check_tc_ui_16 @case_pre_login_validation_tc_ui_3 @case_pre_login_unhappyflow_tc_pl_08 @case_pre_login_unhappyflow_tc_pl_15 @manual_import @cross
    Scenario: Verify that UI display FAQ's valid
      Then User achieves goal "confirm faq categories are visible"

    # Curated manual import:
    # - TC_UI_29: UI FAQ expand/collapse
    @sheet_pre_login_ui_check @tc_ui_29 @case_pre_login_ui_check_tc_ui_29 @manual_import @smoke
    Scenario: Verify the first FAQ item expands and collapses when tapped
      Then User achieves goal "confirm faq first item expands and collapses"

  Rule: FAQs search

    # Curated manual import:
    # - TC_PL_17: Verify search FAQ hợp lệ
    # - TC_PL_18: Verify filter FAQ theo category
    # - Kiểm tra tìm kiếm hợp lệ
    @sheet_pre_login_happyflow @tc_pl_17 @case_pre_login_happyflow_tc_pl_17 @smoke
    Scenario: Verify that search FAQ's valid with empty keyword
      Then User achieves goal "confirm faq search returns results for keyword empty"

    @sheet_pre_login_happyflow @sheet_pre_login_ui_check @tc_pl_18 @tc_ui_17 @case_pre_login_happyflow_tc_pl_18 @case_pre_login_ui_check_tc_ui_17 @smoke
    Scenario: Verify that search FAQ's valid with Accounts keyword
      Then User achieves goal "confirm faq search returns results for keyword Accounts"

    @sheet_pre_login_happyflow @tc_pl_18 @case_pre_login_happyflow_tc_pl_18 @smoke
    Scenario: Verify that search FAQ's valid with Loan keyword
      Then User achieves goal "confirm faq search returns results for keyword Loan"

    @sheet_pre_login_happyflow @tc_pl_18 @case_pre_login_happyflow_tc_pl_18 @smoke
    Scenario: Verify that search FAQ's valid with Deposits keyword
      Then User achieves goal "confirm faq search returns results for keyword Deposits"

    # Curated manual import:
    # - TC_UI_18: Kiểm tra tìm kiếm không hợp lệ
    # - Search FAQ ký tự đặc biệt
    # - TC_PL_16: Search FAQ ký tự đặc biệt
    @sheet_pre_login_ui_check @sheet_pre_login_unhappyflow @tc_ui_18 @tc_pl_16 @tc_faqs_search_special_char @case_pre_login_ui_check_tc_ui_18 @case_pre_login_unhappyflow_tc_pl_16 @manual_import @cross
    Scenario: Verify that search FAQ's invalid with special characters
      Then User achieves goal "confirm faq categories stay visible after special-character search"

    # Curated manual import:
    # - TC_UI_19: Kiểm tra khi không có kết quả tìm kiếm
    # - Search không có kết quả
    # - FAQ API lỗi
    @sheet_pre_login_unhappyflow @sheet_pre_login_ui_check @tc_pl_26 @tc_ui_19 @case_pre_login_unhappyflow_tc_pl_26 @case_pre_login_ui_check_tc_ui_19 @manual_import @cross
    Scenario: Verify that search FAQ's invalid with not existing keyword
      Then User achieves goal "confirm faq search shows no result for keyword notExistKeywork"

    # Curated manual import:
    # - Xóa từ khóa tìm kiếm
    # - TC_UI_20: Xóa từ khóa tìm kiếm
    @sheet_pre_login_happyflow @sheet_pre_login_ui_check @tc_pl_20 @tc_ui_20 @tc_faqs_search_clear @case_pre_login_happyflow_tc_pl_20 @case_pre_login_ui_check_tc_ui_20 @smoke
    Scenario: Verify that search FAQ's reset when clear search data
      Then User achieves goal "confirm faq search reset restores categories after clearing keyword loan"

package io.example.qa.data;

/**
 * Front-end text fragments asserted by more than one test, centralised so a copy wording change is a
 * one-line edit (not a scattered find-and-replace). Keep these as the SMALLEST stable fragment the
 * assertion needs (e.g. "already exists"), not the full localized sentence.
 */
public final class UiText {

    private UiText() {
    }

    /** Duplicate-name validation fragment (brand name / status name "... already exists"). */
    public static final String NAME_ALREADY_EXISTS = "already exists";

    /** Duplicate-email validation message in the Add User dialog. */
    public static final String USER_ALREADY_EXISTS = "The user already exists";

    /**
     * Success-banner copy shown by app after a successful action (custom Zustand alert rendered
     * as a MUI {@code Alert severity="success"}; see {@code AlertBanner}). Assert the stable fragment,
     * not the interpolated entity name (e.g. brand create injects the brand name).
     */
    public static final String BRAND_CREATED = "has been created";
    public static final String BRAND_UPDATED = "has been updated";
    public static final String BRAND_DELETED = "has been successfully deleted";
    public static final String STATUS_CREATED = "The status has been successfully created";
    public static final String STATUS_UPDATED = "The status has been successfully updated";
    public static final String STATUS_DELETED = "The status has been successfully deleted";
    public static final String USER_CREATED = "User created successfully";
    public static final String USER_DELETED = "User successfully deleted";

    /** Webhook success-banner copy (api hook meta.successMessage in the app UI). */
    public static final String WEBHOOK_CREATED = "Webhook created successfully";
    public static final String WEBHOOK_UPDATED = "Webhook updated successfully";
    public static final String WEBHOOK_DELETED = "Webhook deleted successfully";

    /** Test-integration success banner ("The Webhook {id} has been successfully validated"). */
    public static final String WEBHOOK_TEST_VALIDATED = "has been successfully validated";

    /**
     * Duplicate-webhook conflict messages surfaced inline by the FE from the {@code /validate}
     * endpoint (the FE pre-checks uniqueness before POST; a duplicate name POST is a backend 500).
     */
    public static final String WEBHOOK_NAME_EXISTS = "Webhook name already exists";
    public static final String WEBHOOK_URL_EXISTS = "Webhook url already exists";

    /** SIP trunk (VoIP Settings) success-banner copy (api hook meta.successMessage in the app UI). */
    public static final String SIP_TRUNK_CREATED = "SIP trunk created successfully";
    public static final String SIP_TRUNK_UPDATED = "SIP trunk updated successfully";
    public static final String SIP_TRUNK_DELETED = "SIP trunk deleted successfully";

    /** Brand Users (EXAMPLE-198…242) success-banner fragments + empty/no-result copy (app). */
    public static final String BRAND_USER_MAPPED = "has been successfully mapped";
    public static final String BRAND_USER_UNMAPPED = "has been successfully unmapped";
    /** Map User form: shown when the brand has no unmapped Agents (FE fixes the spec's "The are" typo). */
    public static final String NO_AVAILABLE_DIALER_USERS = "There are no available for mapping Dialer users";
    /** Map User search: shown when the search string matches no Agent. */
    public static final String NO_DIALER_USERS_MATCH = "No dialer users match the search string";
    /** Brand Users table empty state: brand has no imported source-system users. */
    public static final String NO_SOURCE_USERS = "No users have been received from the source system";
    /** Brand Users table: a filter matched nothing. */
    public static final String NO_FILTER_RESULTS = "There are no results for the selected filters";

    /**
     * Rule Engine (EXAMPLE-1426 / EXAMPLE-1562 / EXAMPLE-1563) success-banner copy + empty/validation fragments.
     * Success strings come from the app TanStack hook {@code meta.successMessage} (the app UI);
     * note Delete reads "Rule deleted successfully" (no "set") while Create/Update read "Rule set …".
     */
    public static final String RULE_SET_CREATED = "Rule set created successfully";
    public static final String RULE_SET_UPDATED = "Rule set updated successfully";
    public static final String RULE_SET_DELETED = "Rule deleted successfully";
    /** Rule Engine list empty state (no rule sets of the active tab's type yet). */
    public static final String NO_RULE_SETS = "No rule sets have been created yet.";
    /** Rule-set name validation (FE Zod): too long (>64), duplicate, consecutive identical specials. */
    public static final String RULE_NAME_TOO_LONG = "Too long";
    public static final String RULE_NAME_ALREADY_EXISTS = "Already exists";
    public static final String RULE_NAME_SPLIT_SPECIALS = "Split the special characters";

    /**
     * Integration Settings — Generate-API-key confirmation copy (EXAMPLE-128 {@code GenerateAPIKeyDialog}).
     * The title is asserted in full; the warning keeps the smallest stable fragment (the FE renders
     * "Warning! " in a separate bold node before this text). Generating a key shows NO success banner
     * by design (the FE hook sets {@code meta.successMessage:false}).
     */
    public static final String API_KEY_DIALOG_TITLE = "Generate a new API key?";
    public static final String API_KEY_DIALOG_WARNING = "invalidates the previous one";

    /**
     * Lead Queue (EXAMPLE-959 / EXAMPLE-1086 / EXAMPLE-1087 / EXAMPLE-1088) success-banner copy + empty/validation/
     * confirmation fragments. Success strings come from the app TanStack hook
     * {@code meta.successMessage} (the app UI) — note Delete reads "The lead queue
     * has been successfully deleted." (different phrasing from create/update), so the stable fragment is
     * "has been successfully deleted".
     */
    public static final String LEAD_QUEUE_CREATED = "Lead queue created successfully";
    public static final String LEAD_QUEUE_UPDATED = "Lead queue updated successfully";
    public static final String LEAD_QUEUE_DELETED = "has been successfully deleted";
    /** Lead Queues table empty state (no queues match / none created yet). */
    public static final String NO_LEAD_QUEUES = "No lead queues have been created yet";
    /** User / SIP-trunk table search inside the create/edit form: a search matched nothing. */
    public static final String NO_RESULTS_MATCH_SEARCH = "No results match the search query";
    /** Brand-name picker modal: the (client-side) brand search matched no loaded brand. */
    public static final String NO_BRANDS_FOUND = "No brands found";
    /** Create/Edit form: users & SIP-trunks tables before a brand is selected. */
    public static final String CHOOSE_A_BRAND = "Choose a brand to select users and SIP Trunks";
    /** Confirmation-dialog body copy (CreateLeadQueueModal / EditLeadQueueModal / LeadQueuesPage). */
    public static final String CONFIRM_CREATE_LEAD_QUEUE = "Are you sure you want to create a lead queue?";
    public static final String CONFIRM_UPDATE_LEAD_QUEUE = "Are you sure you want to update this lead queue?";
    public static final String CONFIRM_DELETE_LEAD_QUEUE = "Are you sure you want to delete a lead queue?";

    /**
     * Lead-Profile assign/unassign (EXAMPLE-2047 / EXAMPLE-2083) hand-rolled alert copy from
     * {@code LeadAssignmentButton} ({@code useAlertStore.showAlert}; the mutation suppresses the default
     * toast). Assert the stable fragment, not the interpolated lead name. Confirm-dialog titles +
     * primary button labels come from the same component's {@code ConfirmationDialog}.
     */
    public static final String LEAD_ASSIGNED = "was successfully assigned to you";
    public static final String LEAD_UNASSIGNED = "was successfully unassigned";
    public static final String LEAD_ASSIGN_DIALOG_TITLE = "Assign lead";
    public static final String LEAD_UNASSIGN_DIALOG_TITLE = "Unassign lead";
    /** Lead-Profile access-denied screen (403 brand mismatch); stable fragment of both the BE message
     * and the FE fallback ("Access denied. This lead belongs to another brand."). */
    public static final String LEAD_ACCESS_DENIED_BRAND = "belongs to another brand";
    /** Lead-Profile not-found screen (404). */
    public static final String LEAD_NOT_FOUND = "doesn't exist";

    /**
     * Lead-Profile chat panel empty states (EXAMPLE-2055), owned by app in {@code LeadDetailContent} /
     * {@code EmptyChatState}; the live chat is the external {@code crm-dialer-chat} package. app
     * renders exactly ONE empty state, chosen by role × assignment: the assign STUB when the viewer may
     * not chat (an Agent on a lead not assigned to him, or a Manager on an unassigned lead), otherwise
     * the default messenger hint (own lead = editable; Manager/Admin on another's lead = read-only — the
     * editable-vs-readonly affordance itself lives inside the external package and is covered manually).
     */
    public static final String CHAT_STUB = "Assign Client to yourself to start chatting";
    public static final String CHAT_SELECT_MESSENGER =
            "Select a messenger to initiate communication with the client";
    public static final String CHAT_WITH_PREFIX = "Chat with ";

    /**
     * Global "404. Page not found!" overlay (EXAMPLE-2053), shown by {@code Root} over a hidden Outlet when an
     * API call whose URL equals the current path returns 400 — e.g. {@code GET /leads/{invalidId}}, since
     * the BE rejects a non-numeric / non-positive lead id with 400 "invalid lead ID". Distinct from the
     * in-page lead-not-found screen ({@link #LEAD_NOT_FOUND}, a real 404).
     */
    public static final String PAGE_NOT_FOUND = "404. Page not found!";

    /**
     * Lead-Profile "Change Status" dialog (EXAMPLE-2060), opened by the Account-Status pencil for Agent /
     * Manager (hidden for Admin). The dialog is the shared {@code ChangeStatusDialog} component — here in
     * its NON-mandatory variant (a Close button is present, Esc/backdrop dismiss it). Its mandatory
     * after-call variant + the Recall control are telephony-gated ({@code callState===Ended}) and covered
     * manually. Comment limit = 500 chars → over it shows the {@code "Too long"} helper and disables Save.
     * Save opens a ConfirmationDialog (title/message below) → Confirm commits the status change.
     */
    public static final String CHANGE_STATUS_TITLE = "Change Status";
    public static final String COMMENT_TOO_LONG = "Too long";
    public static final String STATUS_CHANGE_CONFIRM_TITLE = "Change the status";
    public static final String STATUS_CHANGE_CONFIRM_MESSAGE = "Are you sure you want to change the status?";
    public static final String STATUS_SAVE = "Save";
    public static final String STATUS_CLOSE = "Close";
    /** Success banner after the lead-status PATCH ({@code useUpdateCustomerStatus} meta.successMessage). */
    public static final String STATUS_CHANGE_SUCCESS = "Status updated successfully";

    /**
     * Lead-Profile manual-call controls (EXAMPLE-2075 trunk selector + EXAMPLE-2078 call button), rendered by
     * app's {@code CustomerCall} ONLY when {@code Features.telephony} is on AND the lead is callable
     * ({@code canCall}) AND no autodialer queue is active. A {@code "SIP Trunk"} MUI Select + a
     * {@code "Start Call"} button; the selector shows {@code "Select"} when the brand has no enabled
     * trunks (Start Call stays disabled) and defaults to the first GLOBAL trunk otherwise. The live-call
     * flow (Calling→Ringing→In-Call, mute, End Call) needs a real SIP answer → covered manually.
     */
    public static final String SIP_TRUNK_LABEL = "SIP Trunk";
    public static final String START_CALL = "Start Call";
    public static final String TRUNK_SELECT_PLACEHOLDER = "Select";

    /**
     * Progressive Dialer Settings (EXAMPLE-2054 configure / EXAMPLE-2056 error handling), the GLOBAL
     * {@code /admin/dialer-settings} page. Copy verbatim from the app source
     * ({@code the app UI} Zod messages, {@code the app UI} meta.successMessage,
     * {@code ConfirmationDialog}/{@code UnsavedChangesDialog} titles). The validation range strings are
     * the canonical values (EXAMPLE-1982 Q4/Q6) AND the strings the FE renders, so a doc-accurate assertion
     * matches the FE. Mode pill: dialRatio==1 → Basic, >1 → Progressive. Master status chip: Active /
     * Disabled.
     */
    public static final String PD_SETTINGS_SAVED = "Settings saved. Changes apply on the next pacing cycle.";
    public static final String PD_MODE_BASIC = "Basic";
    public static final String PD_MODE_PROGRESSIVE = "Progressive";
    public static final String PD_STATUS_ACTIVE = "Active";
    public static final String PD_STATUS_DISABLED = "Disabled";
    public static final String PD_SAVE_CONFIRM_TITLE = "Update the Progressive Dialer settings?";
    public static final String PD_SAVE_CONFIRM_BODY = "Are you sure you want to save changes?";
    public static final String PD_UNSAVED_TITLE = "Save changes before leaving?";
    /** Empty required field (EXAMPLE-2056 Sc4). */
    public static final String PD_FIELD_REQUIRED = "The field is required";
    /** Out-of-range inline errors, one per numeric field (EXAMPLE-2056 Sc4 + EXAMPLE-1982 Q4). */
    public static final String PD_RANGE_DIAL_RATIO = "Range 1.0 - 5.0";
    public static final String PD_RANGE_ABANDON = "Range 0.1% - 100%";
    public static final String PD_RANGE_WAITING = "Range 5 - 30 seconds";
    public static final String PD_RANGE_MAX_DIAL = "Range 10 - 300 seconds";
    public static final String PD_RANGE_MIN_READY = "Range 1 - 10";
    public static final String PD_RANGE_MIN_CALLS = "Range 1 - 100";
    public static final String PD_RANGE_COLD_CAP = "Range 1.0 - 5.0";
    public static final String PD_RANGE_RECOVERY = "Range 1 - 30 minutes";
    /** Cross-field rule the FE enforces (vs analyst Q5 "independent" — filed as a finding). */
    public static final String PD_MAX_DIAL_LT_WAITING = "Cannot be less than Waiting period";
    /** EXAMPLE-2056 error-handling copy (Sc1 server error / Sc2 no permission). */
    public static final String PD_SOMETHING_WENT_WRONG = "Something went wrong";
    public static final String PD_ACCESS_DENIED = "Access denied";

    /**
     * Notification Center (EXAMPLE-1399 system notifications / EXAMPLE-1461 notification management), the Navbar
     * bell {@code MuiPopover}. Tab labels come from app {@code the app UI} ({@code All}
     * / {@code System} / {@code WhatsApp} / {@code Telegram} — CSS-uppercased on screen, so matched
     * case-insensitively); "Clear all" is the popover's bulk-dismiss button; "No new messages" is the
     * empty-list state. The bell delivers the polled list/count (15&nbsp;s); transient WS toasts are a
     * separate, manually-covered surface.
     */
    public static final String NOTIF_TAB_ALL = "All";
    public static final String NOTIF_TAB_SYSTEM = "System";
    public static final String NOTIF_TAB_WHATSAPP = "WhatsApp";
    public static final String NOTIF_TAB_TELEGRAM = "Telegram";
    public static final String NOTIF_CLEAR_ALL = "Clear all";
    public static final String NOTIF_EMPTY = "No new messages";
}

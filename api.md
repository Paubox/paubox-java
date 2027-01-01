# Paubox Java SDK — API Reference

## Email API

Base URL: `https://api.paubox.net/v1/{API_USER}/`  
Authentication: `Authorization: Token token={API_KEY}`

### Setup

```java
ConfigurationManager.getProperties("/path/to/config.properties");
EmailInterface email = new EmailService();
```

`config.properties` must contain:
```
APIKEY=your-api-key
APIUSER=your-api-username
```

---

### sendMessage

Send a HIPAA-compliant email.

```java
SendMessageResponse response = email.sendMessage(message);
```

**Message fields**

| Field | Type | Required | Description |
|---|---|---|---|
| `recipients` | `String[]` | Yes | To addresses |
| `header` | `Header` | Yes | Subject, from, reply-to |
| `content` | `Content` | Yes | Plain text and/or HTML body |
| `cc` | `String[]` | No | CC addresses |
| `bcc` | `String[]` | No | BCC addresses |
| `attachments` | `List<Attachment>` | No | File attachments |
| `allowNonTLS` | `boolean` | No | Allow delivery over non-TLS (default false) |
| `forceSecureNotification` | `String` | No | `"true"` / `"false"` |

**Header fields**

| Field | Type | Required |
|---|---|---|
| `from` | `String` | Yes |
| `subject` | `String` | Yes |
| `replyTo` | `String` | No |

**Attachment fields**

| Field | Type | Description |
|---|---|---|
| `fileName` | `String` | Filename including extension |
| `contentType` | `String` | MIME type (e.g. `application/pdf`) |
| `content` | `String` | Base64-encoded file bytes |

**SendMessageResponse fields**

| Field | Type | Description |
|---|---|---|
| `sourceTrackingId` | `String` | ID for tracking delivery (non-null on success) |
| `data` | `String` | Response data (non-null on success) |
| `errors` | `List<Error>` | Non-null on failure |

---

### getEmailDisposition

Check delivery and open status for a previously sent message.

```java
GetEmailDispositionResponse response = email.getEmailDisposition(sourceTrackingId);
```

**Parameters**

| Parameter | Type | Description |
|---|---|---|
| `sourceTrackingId` | `String` | Tracking ID from `sendMessage` response |

**GetEmailDispositionResponse fields**

| Field | Type | Description |
|---|---|---|
| `sourceTrackingId` | `String` | Echo of the requested ID |
| `data` | `MessageData` | Delivery details (non-null on success) |
| `errors` | `List<Error>` | Non-null on failure |

`MessageData` → `MessageDetails` → `message_deliveries: List<MessageDeliveries>`

**MessageDeliveries fields**

| Field | Type | Description |
|---|---|---|
| `recipient` | `String` | Recipient email address |
| `status` | `MessageStatus` | Delivery and open status |

**MessageStatus fields**

| Field | Type | Description |
|---|---|---|
| `deliveryStatus` | `String` | e.g. `"delivered"` |
| `deliveryTime` | `Timestamp` | When delivered |
| `openedStatus` | `String` | `"opened"` or `"unopened"` |
| `openedTime` | `Timestamp` | When first opened (null if unopened) |

---

## Forms API

Base URL: `https://api.paubox.com/v1/forms`  
Authentication: **None** for respondent endpoints (`getForm`, `submitForm`); **scoped API key** for all other methods

#### Authentication

Respondent endpoints (`getForm`, `submitForm`) are public — no credentials needed, except to submit to a form that [requires hCaptcha](#submitform).

All other Forms methods (management endpoints) require a **scoped API key** with the `forms` scope, created in the Paubox admin dashboard. The SDK sends it as `Authorization: Bearer {FORMS_API_KEY}`. Calling a management method without a key throws `Exception`.

### Setup

Respondent endpoints (public):

```java
FormsInterface forms = new FormsService();
```

Management endpoints — pass the scoped API key explicitly:

```java
FormsInterface forms = new FormsService("your-scoped-api-key");
```

...or set `FORMSAPIKEY` in `config.properties` and use the no-arg constructor:

```java
ConfigurationManager.getProperties("/path/to/config.properties");
FormsInterface forms = new FormsService();
```

`config.properties` (only needed for management endpoints):
```
FORMSAPIKEY=your-scoped-api-key
```

---

### getForm

Retrieve the full definition of a form (HTML, JSON schema, CSS). Public — no API key. Only returns active, non-archived forms; use [`getFormById`](#getformbyid) to fetch a form regardless of state.

```java
Form form = forms.getForm("550e8400-e29b-41d4-a716-446655440000");
```

**Parameters**

| Parameter | Type | Description |
|---|---|---|
| `formId` | `String` | UUID of the form |

**Form response fields**

| Field | Type | Description |
|---|---|---|
| `id` | `String` | Form UUID |
| `title` | `String` | Form title |
| `description` | `String` | Optional description |
| `formHtml` | `String` | Rendered HTML of the form |
| `formJson` | `Object` | JSON schema of the form fields |
| `formCss` | `String` | Custom CSS for the form |
| `vanityUrl` | `String` | Optional vanity URL slug |
| `version` | `int` | Schema version |
| `active` | `boolean` | Whether the form accepts submissions |
| `customerId` | `int` | Owning customer ID |
| `recipient` | `String` | Comma-separated emails notified on submission |
| `signable` | `boolean` | Whether the form has a signature field |
| `signatureConfirmationLabel` | `String` | Label for signature confirmation |
| `submissionCount` | `int` | Total submissions received |
| `type` | `String` | Optional form type (e.g. `marketing_form`) |
| `subscriptionListId` | `String` | Legacy Paubox Marketing subscription list linked to the form, if any (see below) |
| `oldFormId` | `Integer` | Legacy form ID, if migrated |
| `deleted` | `boolean` | Whether the form is soft-deleted |
| `archived` | `boolean` | Whether the form is archived |
| `createdAt` | `String` | ISO 8601 creation timestamp |
| `updatedAt` | `String` | ISO 8601 last-updated timestamp |

`subscriptionListId` links a form to a legacy Paubox Marketing subscription list. The Forms service still honours it for forms already linked that way, but new forms should be linked to a static Marketing segment in the Email API with `POST https://api.paubox.com/v1/email/segments/{segment_id}/forms` (body `{"form_id": "..."}`), which the SDK wraps as [`MarketingService.linkFormToSegment`](#segments).

Throws `IOException` if the form is not found (404).

---

### submitForm

Submit a respondent's answers for a form. Public — no API key, unless the form requires hCaptcha (below). On success the service stores the submission, increments the form's submission count, and emails recipients if configured.

```java
Map<String, Object> data = new HashMap<>();
data.put("first_name", "Jane");
data.put("last_name", "Smith");
data.put("email", "jane@example.com");

FormSubmissionRequest submission = new FormSubmissionRequest(data);
forms.submitForm("550e8400-e29b-41d4-a716-446655440000", submission);
```

**Parameters**

| Parameter | Type | Description |
|---|---|---|
| `formId` | `String` | UUID of the form being submitted |
| `submission` | `FormSubmissionRequest` | Submission payload |

**FormSubmissionRequest fields**

| Field | Type | Required | Description |
|---|---|---|---|
| `formData` | `Map<String, Object>` | Yes | Key-value pairs matching the form's field schema |
| `attachments` | `List<FormSubmissionAttachment>` | No | File attachments |

**FormSubmissionAttachment fields**

| Field | Type | Description |
|---|---|---|
| `name` | `String` | Filename (e.g. `consent.pdf`) |
| `content` | `String` | Base64-encoded file bytes |

Maximum request size is **250 MB** (supports file attachments).

**Example with attachment**

```java
FormSubmissionAttachment attachment = new FormSubmissionAttachment();
attachment.setName("consent.pdf");

byte[] fileBytes = Files.readAllBytes(Paths.get("consent.pdf"));
attachment.setContent(Base64.getEncoder().encodeToString(fileBytes));

List<FormSubmissionAttachment> attachments = new ArrayList<>();
attachments.add(attachment);
submission.setAttachments(attachments);

forms.submitForm(formId, submission);
```

Returns `void` on success (HTTP 201). Throws `Exception` on 400 (missing `form_data`) or 404 (form not found).

**Forms that require hCaptcha:** only a person on the form page can pass that check. For such a form, `submitForm` sends the response with the client's API key instead (`new FormsService(apiKey)` or `FORMSAPIKEY`). The key needs the `forms` scope and access to the form, and is sent only when the form asks for it. Without such a key nothing is submitted, and the `Exception` says the form requires hCaptcha.

---

### listForms

Requires a scoped API key. List forms with optional filtering and pagination.

```java
FormListResponse response = forms.listForms(query);
```

**Parameters**

| Parameter | Type | Description |
|---|---|---|
| `query` | `FormListRequest` | Filters/pagination; `customerId` is required when authenticating with a scoped API key |

**FormListRequest fields** (sent as query parameters, not JSON)

| Field | Type | Description |
|---|---|---|
| `customerId` | `Integer` | Customer ID to list forms for. **Required with a scoped API key** — must equal the key's customer id, otherwise the API returns `403 Forbidden` |
| `formId` | `String` | Filter to a single form UUID |
| `search` | `String` | Substring match against title/description |
| `order` | `String` | `asc` or `desc` (default `desc`) |
| `orderBy` | `String` | `title`, `updated_at`, or `submission_count` (default `created_at`) |
| `archived` | `Boolean` | Filter by archived state |
| `active` | `Boolean` | Filter by active state |
| `page` | `Integer` | Page number (default 1) |
| `items` | `Integer` | Items per page (default 50, max 100) |

**FormListResponse fields**

| Field | Type | Description |
|---|---|---|
| `results` | `List<Form>` | The forms on this page |
| `pageInfo` | `PageInfo` | Pagination metadata |

**PageInfo fields**

| Field | Type | Description |
|---|---|---|
| `count` | `long` | Total matching forms |
| `pages` | `int` | Total pages |
| `page` | `int` | Current page |
| `items` | `int` | Items per page |

---

### createForm

Requires a scoped API key. Create a new form. Returns the new form's UUID.

```java
String newFormId = forms.createForm(request);
```

**Parameters**

| Parameter | Type | Description |
|---|---|---|
| `request` | `CreateFormRequest` | The form to create |

**CreateFormRequest fields**

| Field | Type | Required | Description |
|---|---|---|---|
| `title` | `String` | Yes | Form title |
| `formJson` | `Object` | Yes | JSON schema of the form fields |
| `customerId` | `Integer` | Yes | Owning customer ID |
| `version` | `Integer` | Yes | Schema version |
| `description` | `String` | No | Description |
| `formHtml` | `String` | No | Rendered HTML of the form |
| `formCss` | `String` | No | Custom CSS |
| `recipient` | `String` | No | Comma-separated emails notified on submission |
| `signable` | `Boolean` | No | Whether the form has a signature field |
| `signatureConfirmationLabel` | `String` | No | Label for signature confirmation |
| `subscriptionListId` | `String` | No | Legacy Paubox Marketing subscription list ID (see [`getForm`](#getform)) |
| `type` | `String` | No | Form type (e.g. `marketing_form`) |
| `active` | `Boolean` | No | Whether the form accepts submissions |
| `submissionCount` | `Integer` | No | Initial submission count |

The convenience constructor `CreateFormRequest(String title, Object formJson, Integer customerId, Integer version)` sets the four required fields.

Throws `Exception` if `request`, `title`, `formJson`, `customerId`, or `version` is missing.

---

<a name="getformbyid"></a>
### getFormById

Requires a scoped API key. Retrieve a form by ID regardless of its active/archived state (unlike the public `getForm`).

```java
Form form = forms.getFormById(formId);
```

**Parameters**

| Parameter | Type | Description |
|---|---|---|
| `formId` | `String` | UUID of the form |

Returns a `Form` (same fields as [`getForm`](#getform)). Throws `IOException` if the form is not found (404).

---

### updateForm

Requires a scoped API key. Update a form. PATCH semantics: fields left `null` on the request stay unchanged.

```java
UpdateFormResponse response = forms.updateForm(formId, request);
```

**Parameters**

| Parameter | Type | Description |
|---|---|---|
| `formId` | `String` | UUID of the form to update |
| `request` | `UpdateFormRequest` | Fields to change (null = leave unchanged) |

**UpdateFormRequest fields** (all optional)

| Field | Type | Description |
|---|---|---|
| `title` | `String` | New title |
| `description` | `String` | New description |
| `formJson` | `Object` | New JSON schema |
| `vanityUrl` | `String` | New vanity URL slug |
| `recipient` | `String` | Comma-separated notification emails |
| `active` | `Boolean` | Enable/disable submissions |
| `subscriptionListId` | `String` | Legacy Paubox Marketing subscription list ID (see [`getForm`](#getform)) |

**UpdateFormResponse fields**

| Field | Type | Description |
|---|---|---|
| `detail` | `String` | e.g. `"Form updated successfully"` |
| `formId` | `String` | UUID of the updated form |

Throws `IOException` if the form is not found (404).

---

### archiveForm / unarchiveForm

Requires a scoped API key. Archive or unarchive a form. No request body; returns `void`.

```java
forms.archiveForm(formId);
forms.unarchiveForm(formId);
```

**Parameters**

| Parameter | Type | Description |
|---|---|---|
| `formId` | `String` | UUID of the form |

Throws `IOException` on error (e.g. form not found).

---

### copyForm

Requires a scoped API key. Duplicate an existing form under a new title. Returns the full new `Form`.

```java
Form copy = forms.copyForm(formId, "New title");
```

**Parameters**

| Parameter | Type | Description |
|---|---|---|
| `formId` | `String` | UUID of the source form |
| `newTitle` | `String` | Title for the copy |

Throws `IOException` if the source form is not found (404).

---

### getFormStats

Requires a scoped API key. Get aggregate form/submission counts.

```java
FormStats stats = forms.getFormStats(null);
```

**Parameters**

| Parameter | Type | Description |
|---|---|---|
| `customerId` | `Integer` | Optional customer ID; `null` uses the API key's customer |

**FormStats fields**

| Field | Type | Description |
|---|---|---|
| `activeFormCount` | `long` | Number of active forms |
| `totalSubmissionCount` | `long` | Total submissions across forms |
| `submissionsLast7Days` | `long` | Submissions in the last 7 days |

---

### listFormSubmissions

Requires a scoped API key. List a form's submissions with optional filtering and pagination.

```java
FormSubmissionListResponse response = forms.listFormSubmissions(formId, query);
```

**Parameters**

| Parameter | Type | Description |
|---|---|---|
| `formId` | `String` | UUID of the form |
| `query` | `FormSubmissionListRequest` | Optional filters/pagination; pass `null` for all defaults |

**FormSubmissionListRequest fields** (all optional; sent as query parameters, not JSON)

| Field | Type | Description |
|---|---|---|
| `submissionId` | `String` | Filter to a single submission |
| `order` | `String` | `asc` or `desc` |
| `orderBy` | `String` | `submitter_email` (default `created_at`) |
| `page` | `Integer` | Page number (default 1) |
| `items` | `Integer` | Items per page (default 50, max 100) |

**FormSubmissionListResponse fields**

| Field | Type | Description |
|---|---|---|
| `data` | `List<FormSubmission>` | The submissions on this page |
| `total` | `long` | Total matching submissions |
| `page` | `int` | Current page |
| `items` | `int` | Items per page |

**FormSubmission fields**

| Field | Type | Description |
|---|---|---|
| `id` | `String` | Submission UUID |
| `formId` | `String` | UUID of the form |
| `formData` | `String` | The submission's answers as a JSON string |
| `storageType` | `String` | Where the submission is stored |
| `storageUrl` | `String` | Storage URL (nullable) |
| `submitterEmail` | `String` | Respondent's email (nullable) |
| `recipients` | `String` | Notified recipients (nullable) |
| `attachment` | `String` | Attachment reference (nullable) |
| `attachmentName` | `String` | Attachment filename (nullable) |
| `attachmentUrl` | `String` | Attachment URL (nullable) |
| `attachmentType` | `String` | Attachment MIME type (nullable) |
| `createdAt` | `String` | ISO 8601 creation timestamp |

Throws `IOException` if the form is not found (404).

---

### downloadSubmissionsCsv

Requires a scoped API key. Download all of a form's submissions as CSV. Returns the raw `text/csv` bytes.

```java
byte[] csv = forms.downloadSubmissionsCsv(formId);
```

**Parameters**

| Parameter | Type | Description |
|---|---|---|
| `formId` | `String` | UUID of the form |

Throws `Exception` on a non-200 response.

---

### downloadSubmissionCsv

Requires a scoped API key. Download a single submission as CSV. Returns the raw `text/csv` bytes.

```java
byte[] csv = forms.downloadSubmissionCsv(formId, submissionId);
```

**Parameters**

| Parameter | Type | Description |
|---|---|---|
| `formId` | `String` | UUID of the form |
| `submissionId` | `String` | UUID of the submission |

Throws `Exception` on a non-200 response.

---

### downloadSubmissionPdf

Requires a scoped API key. Download a single submission as PDF. Returns the raw `application/pdf` bytes.

```java
byte[] pdf = forms.downloadSubmissionPdf(formId, submissionId);
```

**Parameters**

| Parameter | Type | Description |
|---|---|---|
| `formId` | `String` | UUID of the form |
| `submissionId` | `String` | UUID of the submission |

Throws `Exception` on a non-200 response.
## Webhooks API

Base URL: `https://api.paubox.com/v1/webhooks`  
Authentication: **scoped API key**, sent as `Authorization: Bearer {WEBHOOKS_API_KEY}`

A webhook endpoint is a URL you own that Paubox notifies when something happens. `WebhookService`
manages those subscriptions: which URL to notify, and for which events.

Every request carries the `/endpoints` resource. The bare base is unrouted on the public gateway
by design: the rule is scoped to `/endpoints` so the producers' event-ingest route stays private.

Which events a key may subscribe to follows from its scopes. The SDK does not inspect them, so an
event the key is not scoped for returns 403 and an unrecognised one 422.

**Available events**

| Event | Fires when |
| --- | --- |
| `forms.submission.created` | A form submission is received |
| `api_mail_log_delivered` | An Email API message is delivered |
| `api_mail_log_opened` | A delivered message is opened |
| `api_mail_log_temporary_failure` | Delivery fails temporarily |
| `api_mail_log_permanent_failure` | Delivery fails permanently |
| `email.inbound.received` | Inbound mail is received |

The four Email API events keep their legacy `api_mail_log_` names, so a receiver written
against the old Email API webhooks keeps working unchanged. Note these are the names on
the wire: `delivered` or `failed` on their own are rejected as unknown.

The SDK does not check these names. The catalog lives in the service, so an event added
later works here without upgrading the SDK.

### Setup

```java
import com.paubox.service.WebhookInterface;
import com.paubox.service.WebhookService;

WebhookInterface webhooks = new WebhookService("YOUR-SCOPED-API-KEY");
```

The no-arg constructor reads `Constants.WEBHOOKS_API_KEY`, which `ConfigurationManager` fills from
the `WEBHOOKSAPIKEY` property. A third constructor takes a base URL and a `WebhookTransport`, for
staging, regional endpoints, and tests.

---

### `listWebhookEndpoints()` / `listWebhookEndpoints(WebhookEndpointListRequest)`

**Endpoint:** `GET /endpoints`

Returns the endpoints this key can act on. Endpoints carrying an event the key is not scoped for
are filtered out by the service.

**Parameters**

| Parameter | Type | Description |
|---|---|---|
| `page` | `Integer` | Optional. 1-based page number |
| `items` | `Integer` | Optional. Page size |

A null field is left off the query string, letting the service pick its own default.

**Returns** `WebhookEndpointListResponse` — `getData()` plus `getPageInfo()`. The envelope is kept
rather than flattened to the rows: `getPageInfo().getCount()` is the total number of matching
endpoints, not the length of `getData()`, and a caller paginating needs it.

```java
WebhookEndpointListResponse result = webhooks.listWebhookEndpoints();

WebhookEndpointListRequest request = new WebhookEndpointListRequest();
request.setPage(2);
request.setItems(25);
WebhookEndpointListResponse page2 = webhooks.listWebhookEndpoints(request);
```

---

### `createWebhookEndpoint(CreateWebhookEndpointRequest)`

**Endpoint:** `POST /endpoints`

**Parameters**

| Parameter | Type | Required | Description |
|---|---|---|---|
| `targetUrl` | `String` | Yes | An https URL resolving to a publicly routable address |
| `events` | `List<String>` | Yes | Non-empty list of event names |

**Returns** `CreatedWebhookEndpoint`, carrying `getSigningSecret()`.

```java
CreatedWebhookEndpoint created = webhooks.createWebhookEndpoint(
    new CreateWebhookEndpointRequest(
        "https://example.com/paubox-webhook",
        Arrays.asList("forms.submission.created")));

created.getSigningSecret(); // whsec_...
```

The signing secret is returned **only here**. It is absent from get and list and cannot be read
back: recovering from a lost secret means replacing the endpoint. That is why it lives on
`CreatedWebhookEndpoint` and no other type.

Event names are not validated client-side — the catalog belongs to the service and grows without
an SDK release.

Throws `PauboxWebhooksException` with status 422 for a missing or malformed `targetUrl`, an empty
`events`, an unrecognised event, or a `targetUrl` that already has an endpoint; 403 for an event
this key is not scoped for.

---

### `getWebhookEndpoint(String id)`

**Endpoint:** `GET /endpoints/{id}`

**Parameters**

| Parameter | Type | Description |
|---|---|---|
| `id` | `String` | Endpoint UUID |

**Returns** `WebhookEndpoint`, unwrapped from its `data` envelope. The signing secret is not
included.

Throws `PauboxWebhooksException` with status 404 if no such endpoint exists, or it belongs to
another account. An id that is not UUID-shaped throws with status 0, before any request is sent.

---

### `updateWebhookEndpoint(String id, UpdateWebhookEndpointRequest)`

**Endpoint:** `PATCH /endpoints/{id}`

A partial update: null fields are left out of the request rather than sent as null, so changing
the status leaves the URL and events alone.

**Parameters**

| Parameter | Type | Required | Description |
|---|---|---|---|
| `targetUrl` | `String` | No | New delivery target |
| `status` | `String` | No | `"active"` or `"disabled"` |
| `events` | `List<String>` | No | Replaces the list rather than adding to it |

```java
UpdateWebhookEndpointRequest update = new UpdateWebhookEndpointRequest();
update.setStatus("disabled");

WebhookEndpoint updated = webhooks.updateWebhookEndpoint(id, update);
```

`disabled` pauses deliveries without losing the subscription; `active` resumes them.

---

### `deleteWebhookEndpoint(String id)`

**Endpoint:** `DELETE /endpoints/{id}`

Returns nothing — the service answers `204 No Content`. Deleting stops every event on that
endpoint and discards its signing secret.

```java
webhooks.deleteWebhookEndpoint(id);
```

---

### Webhook errors

Every non-2xx response throws `com.paubox.common.PauboxWebhooksException`, which carries the
status and raw body separately so they can be branched on rather than parsed out of a message
string:

```java
try {
    webhooks.createWebhookEndpoint(request);
} catch (PauboxWebhooksException e) {
    e.getStatusCode();   // 422, or 0 when the request never left the SDK
    e.getMessage();      // createWebhookEndpoint failed: HTTP 422: target_url: ...
    e.getUrl();
    e.getResponseBody(); // raw response
}
```

The service's own message is promoted onto the exception message, since a bare status says
nothing about which field was wrong. A body that is not JSON leaves the message as just the
status, with the raw body still on `getResponseBody()`.

## Email API: Marketing

Base URL: `https://api.paubox.com/v1/email`  
Authentication: `Authorization: Token token={API_KEY}`, the same Email API key the email endpoints use

Contacts, segments, topics, events, broadcasts, automations, imports, exports, templates,
suppressions, settings and the audit log are part of the Paubox Email API. `MarketingService` covers
every customer operation in the contract. Keys with the `email_api` or `marketing` scope both work;
there is no separate key.

### Setup

```java
import com.paubox.service.MarketingInterface;
import com.paubox.service.MarketingService;

ConfigurationManager.getProperties("/path/to/config.properties");
MarketingInterface marketing = new MarketingService();
```

The no-arg constructor reads `Constants.API_KEY` (the `APIKEY` property). `new MarketingService(apiKey)`
takes the key directly, and `new MarketingService(apiKey, baseUrl, transport)` takes a base URL and a
`WebhookTransport`, for staging and tests.

### Conventions

- **Request bodies** are `Map<String, Object>` with the contract's snake_case field names. They are
  sent as JSON as given, so a `null` value is sent as `null` (for example, to clear a contact
  property).
- **Creates and updates** that the contract answers with `{"object", "id"}` return
  `MarketingObjectResponse` (`getObject()`, `getId()`). **Deletes** return the same type with
  `isDeleted()` set to `true`.
- **Lists** return `MarketingListResponse`: `getObject()` (`"list"`), `isHasMore()` and `getData()`, a
  `List<JsonNode>`, newest first.
- **Everything else** (single reads, status changes, previews, metrics, imports, exports, templates,
  suppressions, settings) returns the response body as a Jackson `JsonNode`. Templates and template
  folders answer create, update, publish, duplicate and revert with the full object, as do
  `createSuppression`, `createExport` (HTTP 202), `createContactImport` and `startContactImport`;
  those are not `{"object", "id"}` references.
- **Path ids** are URL-encoded (a space is sent as `%20`), so contacts can be addressed by email,
  events by name, templates by alias and suppressions by email address.
- Timestamps are RFC 3339 strings and ids are UUIDs.

### Paging and filters

Every `list*` method takes a `MarketingListRequest`, or `null` for the first page with the default
size.

| Field | Type | Description |
|---|---|---|
| `limit` | `Integer` | 1-100, default 20 |
| `after` | `String` | The `id` of the last item you have: returns the next (older) page |
| `before` | `String` | The `id` of the first item you have: returns the previous (newer) page |
| `setParam(name, value)` | `Object` | Any other query filter from the contract (`status`, `search`, `type`, ...). A `Collection` is sent comma-separated; a `null` value is left out |

```java
MarketingListRequest request = new MarketingListRequest();
request.setLimit(100);
MarketingListResponse page = marketing.listContacts(request);

while (page.isHasMore()) {
    List<JsonNode> rows = page.getData();
    request.setAfter(rows.get(rows.size() - 1).get("id").asText());
    page = marketing.listContacts(request);
}
```

The metrics methods take their query parameters as a `Map<String, Object>` in the same way.

### Errors

A non-2xx response throws `com.paubox.common.PauboxEmailApiException`. Errors come back in one of
two formats:

- Marketing resources (contacts, segments, broadcasts and the rest) answer
  `{"statusCode": 403, "name": "invalid_api_key", "message": "API key is invalid"}`.
- Templates, template folders and suppressions answer authentication failures (a bad key or an
  inactive account) as
  `{"errors": [{"code": 401, "title": "Invalid Access Token", "details": "Access token is missing or does not match endpoint username"}]}`.
  Their other errors use the first format.

`getName()` is `name`, or `errors[0].title` when there is no `name`; the message carries `message`,
or `errors[0].details`. The HTTP status (also `errors[0].code`) is on `getStatusCode()`. Switch on
the status and `getName()`, since the message is for people and can change.

`getMessage()` and `getUrl()` never carry the values you put in the path or query: each id, email
address, event name or template alias is replaced with `{redacted}` and the query string is dropped,
so contact email addresses don't end up in logs. `getResponseBody()` is the raw response.

```java
try {
    marketing.createContact(contact);
} catch (PauboxEmailApiException e) {
    e.getStatusCode();   // 409, or 0 when the request never left the SDK
    e.getName();         // "conflict"
    e.getMessage();      // POST https://api.paubox.com/v1/email/contacts failed: HTTP 409 conflict: ...
    e.getUrl();          // https://api.paubox.com/v1/email/contacts/{redacted} for a path with an id
    e.getResponseBody(); // raw response
}
```

| Status | `name` | When |
|---|---|---|
| 401 | `missing_api_key` | No key was sent |
| 401 | `Invalid Access Token` | Templates, template folders and suppressions: the key is wrong or the account isn't active |
| 403 | `invalid_api_key` | The key is unknown, revoked or lacks the `email_api` / `marketing` scope |
| 403 | `forbidden` | The key's Email API account isn't active |
| 404 | `not_found` | The resource isn't one of your account's |
| 409 | `conflict` | A duplicate name or email, or the resource's state doesn't allow the action |
| 422 | `validation_error` | A field outside its rules; the message names it |
| 429 | `rate_limit_exceeded` | Back off and retry |
| 500 | `internal_server_error` | Something failed on Paubox's side |
| 503 | `service_unavailable` | A dependency is unreachable. Retry with backoff |

A null body, an empty id, an id of `.` or `..`, an empty recipients `type`, or an empty email or id
list is rejected locally with
`getStatusCode()` of 0, before any request is made.

---

### Contacts

| Method | Endpoint | Returns |
|---|---|---|
| `listContacts(MarketingListRequest)` | `GET /contacts` (filters `segment_id`, `search`, `deleted`, `status`) | `MarketingListResponse` |
| `createContact(Map)` | `POST /contacts` | `MarketingObjectResponse` |
| `getContact(String contact)` | `GET /contacts/{contact}` | `JsonNode` |
| `updateContact(String contact, Map)` | `PATCH /contacts/{contact}` | `MarketingObjectResponse` |
| `deleteContact(String contact)` | `DELETE /contacts/{contact}` | `MarketingObjectResponse` |
| `restoreContact(String contact)` | `POST /contacts/{contact}/restore` | `MarketingObjectResponse` |
| `listContactSegments(String contact, MarketingListRequest)` | `GET /contacts/{contact}/segments` | `MarketingListResponse` |
| `addContactToSegment(String contact, String segmentId)` | `POST /contacts/{contact}/segments/{segment_id}` | `MarketingObjectResponse` |
| `removeContactFromSegment(String contact, String segmentId)` | `DELETE /contacts/{contact}/segments/{segment_id}` | `MarketingObjectResponse` |
| `listContactTopics(String contact, MarketingListRequest)` | `GET /contacts/{contact}/topics` | `MarketingListResponse` |
| `updateContactTopics(String contact, Map)` | `PATCH /contacts/{contact}/topics` | `MarketingObjectResponse` |
| `listContactActivity(String contact, MarketingListRequest)` | `GET /contacts/{contact}/activity` (filter `type`) | `MarketingListResponse` |
| `getContactEngagement(String contact)` | `GET /contacts/{contact}/engagement` | `JsonNode` |
| `listContactConsentHistory(String contact, MarketingListRequest)` | `GET /contacts/{contact}/consent-history` | `MarketingListResponse` |

`contact` is the contact's id or email address. Deleting is a soft delete; `restoreContact` brings the
contact back within 30 days.

```java
Map<String, Object> contact = new HashMap<>();
contact.put("email", "jane@example.com");
contact.put("first_name", "Jane");
MarketingObjectResponse created = marketing.createContact(contact);

JsonNode jane = marketing.getContact("jane@example.com");

Map<String, Object> properties = new HashMap<>();
properties.put("plan", "pro");
marketing.updateContact("jane@example.com", Collections.singletonMap("properties", properties));
```

### Contact properties

| Method | Endpoint | Returns |
|---|---|---|
| `listContactProperties(MarketingListRequest)` | `GET /contact-properties` | `MarketingListResponse` |
| `createContactProperty(Map)` | `POST /contact-properties` | `MarketingObjectResponse` |
| `getContactProperty(String id)` | `GET /contact-properties/{id}` | `JsonNode` |
| `updateContactProperty(String id, Map)` | `PATCH /contact-properties/{id}` | `MarketingObjectResponse` |
| `deleteContactProperty(String id)` | `DELETE /contact-properties/{id}` | `MarketingObjectResponse` |

```java
Map<String, Object> property = new HashMap<>();
property.put("key", "plan");
property.put("type", "string");
property.put("fallback_value", "free");
marketing.createContactProperty(property);
```

### Contact imports

| Method | Endpoint | Returns |
|---|---|---|
| `listContactImports(MarketingListRequest)` | `GET /contacts/imports` (filter `status`) | `MarketingListResponse` |
| `createContactImport(Map)` | `POST /contacts/imports` | `JsonNode` |
| `getContactImport(String id)` | `GET /contacts/imports/{id}` | `JsonNode` |
| `previewContactImport(String id)` | `GET /contacts/imports/{id}/preview` | `JsonNode` |
| `startContactImport(String id, Map)` | `POST /contacts/imports/{id}/start` | `JsonNode` |

Create the import with the file's exact size, `PUT` the file to the returned `upload.url` with the
returned headers, preview it, then start it with a column map. Poll `getContactImport` until
`status` is `completed`, `failed` or `stopped`. The SDK sends the JSON (presigned upload) form of
`POST /contacts/imports`; the single-request `multipart/form-data` form is not wrapped.

```java
Map<String, Object> upload = new HashMap<>();
upload.put("file_name", "contacts.csv");
upload.put("content_type", "text/csv");
upload.put("size_bytes", 48213);
JsonNode contactImport = marketing.createContactImport(upload);
String uploadUrl = contactImport.get("upload").get("url").asText();

Map<String, Object> start = new HashMap<>();
start.put("column_map", Collections.singletonMap("email", "Email"));
start.put("on_conflict", "upsert");
marketing.startContactImport(contactImport.get("id").asText(), start);
```

### Segments

| Method | Endpoint | Returns |
|---|---|---|
| `listSegments(MarketingListRequest)` | `GET /segments` (filter `type`) | `MarketingListResponse` |
| `createSegment(Map)` | `POST /segments` | `MarketingObjectResponse` |
| `previewSegment(Map)` | `POST /segments/preview` | `JsonNode` |
| `getSegmentMetrics(Map params)` | `GET /segments/metrics` (`metrics`, `dimensions`, `segment_id`) | `JsonNode` |
| `getSegment(String id)` | `GET /segments/{id}` | `JsonNode` |
| `updateSegment(String id, Map)` | `PATCH /segments/{id}` | `MarketingObjectResponse` |
| `deleteSegment(String id)` | `DELETE /segments/{id}` | `MarketingObjectResponse` |
| `listSegmentContacts(String id, MarketingListRequest)` | `GET /segments/{id}/contacts` | `MarketingListResponse` |
| `linkFormToSegment(String id, String formId)` | `POST /segments/{id}/forms` | `MarketingObjectResponse` |
| `unlinkFormFromSegment(String id, String formId)` | `DELETE /segments/{id}/forms/{form_id}` | `MarketingObjectResponse` |

Omit `filter` for a static segment. `linkFormToSegment` links a Paubox Forms form to a **static**
segment: each submission creates or updates the contact and adds it to the segment. It replaces the
legacy `subscriptionListId` on forms. A form links to at most one segment (409 otherwise), and a
dynamic segment is 422.

```java
Map<String, Object> rule = new HashMap<>();
rule.put("type", "rule");
rule.put("field", "contact.properties.plan");
rule.put("operator", "eq");
rule.put("value", "pro");

Map<String, Object> dynamic = new HashMap<>();
dynamic.put("name", "Pro plan");
dynamic.put("filter", rule);
marketing.createSegment(dynamic);

MarketingObjectResponse signups = marketing.createSegment(Collections.singletonMap("name", "Form signups"));
marketing.linkFormToSegment(signups.getId(), "your-form-id");
```

### Topics

| Method | Endpoint | Returns |
|---|---|---|
| `listTopics(MarketingListRequest)` | `GET /topics` | `MarketingListResponse` |
| `createTopic(Map)` | `POST /topics` | `MarketingObjectResponse` |
| `getTopic(String id)` | `GET /topics/{id}` | `JsonNode` |
| `updateTopic(String id, Map)` | `PATCH /topics/{id}` | `MarketingObjectResponse` |
| `deleteTopic(String id)` | `DELETE /topics/{id}` | `MarketingObjectResponse` |

```java
Map<String, Object> topic = new HashMap<>();
topic.put("name", "Product news");
topic.put("default_subscription", "opt_in");
topic.put("visibility", "public");
marketing.createTopic(topic);
```

### Events

| Method | Endpoint | Returns |
|---|---|---|
| `listEvents(MarketingListRequest)` | `GET /events` (filters `system`, `search`) | `MarketingListResponse` |
| `createEvent(Map)` | `POST /events` | `MarketingObjectResponse` |
| `sendEvent(Map)` | `POST /events/send` | `JsonNode` |
| `getEvent(String event)` | `GET /events/{id}` | `JsonNode` |
| `updateEvent(String event, Map)` | `PATCH /events/{id}` | `MarketingObjectResponse` |
| `deleteEvent(String event)` | `DELETE /events/{id}` | `MarketingObjectResponse` |

`event` is the event definition's id or name. `sendEvent` starts matching automations; send it to
exactly one of `contact_id`, `email` or `segment_id`.

```java
Map<String, Object> payload = new HashMap<>();
payload.put("plan", "pro");

Map<String, Object> event = new HashMap<>();
event.put("event", "plan_upgraded");
event.put("email", "jane@example.com");
event.put("payload", payload);
JsonNode accepted = marketing.sendEvent(event);
```

### Broadcasts

| Method | Endpoint | Returns |
|---|---|---|
| `listBroadcasts(MarketingListRequest)` | `GET /broadcasts` (filter `status`) | `MarketingListResponse` |
| `createBroadcast(Map)` | `POST /broadcasts` | `MarketingObjectResponse` |
| `getBroadcastMetrics(Map params)` | `GET /broadcasts/metrics` | `JsonNode` |
| `getBroadcast(String id)` | `GET /broadcasts/{id}` | `JsonNode` |
| `updateBroadcast(String id, Map)` | `PATCH /broadcasts/{id}` | `MarketingObjectResponse` |
| `deleteBroadcast(String id)` | `DELETE /broadcasts/{id}` | `MarketingObjectResponse` |
| `duplicateBroadcast(String id)` | `POST /broadcasts/{id}/duplicate` | `MarketingObjectResponse` |
| `getBroadcastAudience(String id)` | `GET /broadcasts/{id}/audience` | `JsonNode` |
| `previewBroadcast(String id, Map)` | `POST /broadcasts/{id}/preview` | `JsonNode` |
| `testBroadcast(String id, Map)` | `POST /broadcasts/{id}/test` | `JsonNode` |
| `sendBroadcast(String id, Map)` | `POST /broadcasts/{id}/send` | `JsonNode` |
| `cancelBroadcast(String id)` | `POST /broadcasts/{id}/cancel` | `JsonNode` |
| `listBroadcastRecipients(String id, String type, MarketingListRequest)` | `GET /broadcasts/{id}/recipients` (`type` required; filters `email`, `bounce_type`, `url`) | `MarketingListResponse` |
| `listBroadcastClickedLinks(String id, MarketingListRequest)` | `GET /broadcasts/{id}/clicked-links` | `MarketingListResponse` |

`previewBroadcast` and `sendBroadcast` accept `null` for an empty body. Creating a broadcast makes a
draft; sending is its own call, and needs a physical address in settings.

```java
JsonNode audience = marketing.getBroadcastAudience(broadcastId);

Map<String, Object> send = new HashMap<>();
send.put("scheduled_at", "in 2 hours");
send.put("expected_recipients_count", audience.get("recipients_count").asInt());
JsonNode scheduled = marketing.sendBroadcast(broadcastId, send);

Map<String, Object> metrics = new HashMap<>();
metrics.put("broadcast_id", Arrays.asList(broadcastId));
JsonNode results = marketing.getBroadcastMetrics(metrics);
```

### Automations

| Method | Endpoint | Returns |
|---|---|---|
| `listAutomations(MarketingListRequest)` | `GET /automations` (filter `status`) | `MarketingListResponse` |
| `createAutomation(Map)` | `POST /automations` | `MarketingObjectResponse` |
| `getAutomationMetrics(Map params)` | `GET /automations/metrics` | `JsonNode` |
| `getAutomation(String id)` | `GET /automations/{id}` | `JsonNode` |
| `updateAutomation(String id, Map)` | `PATCH /automations/{id}` | `MarketingObjectResponse` |
| `deleteAutomation(String id)` | `DELETE /automations/{id}` | `MarketingObjectResponse` |
| `duplicateAutomation(String id)` | `POST /automations/{id}/duplicate` | `MarketingObjectResponse` |
| `stopAutomation(String id, Map)` | `POST /automations/{id}/stop` | `JsonNode` |
| `listAutomationRuns(String id, MarketingListRequest)` | `GET /automations/{id}/runs` (filters `status`, `contact_id`) | `MarketingListResponse` |
| `getAutomationRun(String id, String runId)` | `GET /automations/{id}/runs/{run_id}` | `JsonNode` |

Automations are created `disabled`; enable one with `updateAutomation(id, {"status": "enabled"})`.
`stopAutomation` accepts `null`, or `{"cancel_runs": true}` to cancel open runs now.

```java
marketing.updateAutomation(automationId, Collections.singletonMap("status", "enabled"));
marketing.stopAutomation(automationId, Collections.singletonMap("cancel_runs", true));
```

### Exports

| Method | Endpoint | Returns |
|---|---|---|
| `listExports(MarketingListRequest)` | `GET /exports` | `MarketingListResponse` |
| `createExport(Map)` | `POST /exports` | `JsonNode` |
| `getExport(String id)` | `GET /exports/{id}` | `JsonNode` |

Poll `getExport` until `status` is `completed`; the response then has a `download_url` valid for 15
minutes.

```java
JsonNode export = marketing.createExport(Collections.singletonMap("type", "contacts"));
JsonNode ready = marketing.getExport(export.get("id").asText());
```

### Audit log

| Method | Endpoint | Returns |
|---|---|---|
| `listAuditLog(MarketingListRequest)` | `GET /audit-log` (filters `actor_type`, `actor_id`, `action`, `resource_type`, `resource_id`, `resource_name`, `start_date`, `end_date`) | `MarketingListResponse` |

```java
MarketingListRequest request = new MarketingListRequest();
request.setLimit(50);
request.setParam("action", "broadcast.scheduled").setParam("start_date", "2026-10-01");
MarketingListResponse entries = marketing.listAuditLog(request);
```

### Settings

| Method | Endpoint | Returns |
|---|---|---|
| `getSettings()` | `GET /settings` | `JsonNode` |
| `updateSettings(Map)` | `PATCH /settings` | `JsonNode` |

Sending a broadcast or enabling an automation needs `business.physical_address`.

```java
Map<String, Object> business = new HashMap<>();
business.put("company_name", "Example Health");
business.put("physical_address", "1 Main St, San Francisco, CA 94105");
marketing.updateSettings(Collections.singletonMap("business", business));
```

### Templates

| Method | Endpoint | Returns |
|---|---|---|
| `listTemplates(MarketingListRequest)` | `GET /templates` (filter `folder_id`) | `MarketingListResponse` |
| `createTemplate(Map)` | `POST /templates` | `JsonNode` |
| `getTemplate(String template)` | `GET /templates/{template}` | `JsonNode` |
| `updateTemplate(String template, Map)` | `PATCH /templates/{template}` | `JsonNode` |
| `deleteTemplate(String template)` | `DELETE /templates/{template}` | `MarketingObjectResponse` |
| `publishTemplate(String template)` | `POST /templates/{template}/publish` | `JsonNode` |
| `duplicateTemplate(String template)` | `POST /templates/{template}/duplicate` | `JsonNode` |
| `renderTemplate(String template, Map)` | `POST /templates/{template}/render` | `JsonNode` |
| `revertTemplate(String template, String versionId)` | `POST /templates/{template}/revert` | `JsonNode` |
| `listTemplateVersions(String template, MarketingListRequest)` | `GET /templates/{template}/versions` | `MarketingListResponse` |
| `getTemplateVersion(String template, String versionId)` | `GET /templates/{template}/versions/{version_id}` | `JsonNode` |

`template` is the template's id or alias.

```java
JsonNode published = marketing.publishTemplate("welcome-email");
```

### Template folders

| Method | Endpoint | Returns |
|---|---|---|
| `listTemplateFolders(MarketingListRequest)` | `GET /template-folders` | `MarketingListResponse` |
| `createTemplateFolder(Map)` | `POST /template-folders` | `JsonNode` |
| `getTemplateFolder(String id)` | `GET /template-folders/{id}` | `JsonNode` |
| `updateTemplateFolder(String id, Map)` | `PATCH /template-folders/{id}` | `JsonNode` |
| `deleteTemplateFolder(String id)` | `DELETE /template-folders/{id}` | `MarketingObjectResponse` |

```java
JsonNode folder = marketing.createTemplateFolder(Collections.singletonMap("name", "Onboarding"));
```

### Suppressions

| Method | Endpoint | Returns |
|---|---|---|
| `listSuppressions(MarketingListRequest)` | `GET /suppressions` (filters `origin`, `reason`) | `MarketingListResponse` |
| `createSuppression(Map)` | `POST /suppressions` | `JsonNode` |
| `getSuppression(String suppression)` | `GET /suppressions/{suppression}` | `JsonNode` |
| `deleteSuppression(String suppression)` | `DELETE /suppressions/{suppression}` | `MarketingObjectResponse` |
| `addSuppressions(List<String> emails)` | `POST /suppressions/batch/add` | `JsonNode` |
| `removeSuppressions(List<String> emails)` | `POST /suppressions/batch/remove` (`emails`) | `JsonNode` |
| `removeSuppressionsByIds(List<String> ids)` | `POST /suppressions/batch/remove` (`ids`) | `JsonNode` |

`suppression` is the suppression's id or email address. The batch methods take 1 to 100 addresses
or ids and answer with one entry per row that existed under `data`.

```java
marketing.addSuppressions(Arrays.asList("a@example.com", "b@example.com"));
JsonNode suppression = marketing.getSuppression("a@example.com");
```

### Not wrapped

- **Brands** (`/brands`) are not published at the public base URL.
- **Unsubscribe page logo** (`PUT` / `DELETE /settings/unsubscribe_page/logo`) is in the contract but
  not available yet.
- There are no webhook endpoints under `/v1/email`. Webhook subscriptions are managed through the
  Webhooks API (`WebhookService`).

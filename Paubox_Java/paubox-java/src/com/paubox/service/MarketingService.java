package com.paubox.service;

import java.io.IOException;
import java.net.URLEncoder;
import java.util.Collection;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.paubox.common.Constants;
import com.paubox.common.PauboxEmailApiException;
import com.paubox.data.MarketingListRequest;
import com.paubox.data.MarketingListResponse;
import com.paubox.data.MarketingObjectResponse;

public class MarketingService implements MarketingInterface {

	private static final String EMAIL_API_URL = "https://api.paubox.com/v1/email";
	private static final String REDACTED = "{redacted}";
	private static final Set<String> PATH_LITERALS = new HashSet<String>(Arrays.asList("activity", "add",
			"audience", "audit-log", "automations", "batch", "broadcasts", "cancel", "clicked-links",
			"consent-history", "contact-properties", "contacts", "duplicate", "engagement", "events", "exports",
			"forms", "imports", "metrics", "preview", "publish", "recipients", "remove", "render", "restore",
			"revert", "runs", "segments", "send", "settings", "start", "stop", "suppressions", "template-folders",
			"templates", "test", "topics", "versions"));

	private final String apiKey;
	private final String baseUrl;
	private final WebhookTransport transport;

	public MarketingService() {
		this(Constants.API_KEY);
	}

	public MarketingService(String apiKey) {
		this(apiKey, EMAIL_API_URL, new ApiHelperTransport());
	}

	public MarketingService(String apiKey, String baseUrl, WebhookTransport transport) {
		this.apiKey = apiKey;
		this.baseUrl = normalizeBaseUrl(baseUrl);
		this.transport = transport;
	}

	public MarketingListResponse listContacts(MarketingListRequest request) throws Exception {
		return list("/contacts", request);
	}

	public MarketingObjectResponse createContact(Map<String, Object> contact) throws Exception {
		return object("POST", "/contacts", required(contact, "contact"));
	}

	public JsonNode getContact(String contact) throws Exception {
		return call("GET", "/contacts/" + segment(contact, "contact"), null);
	}

	public MarketingObjectResponse updateContact(String contact, Map<String, Object> changes) throws Exception {
		return object("PATCH", "/contacts/" + segment(contact, "contact"), required(changes, "changes"));
	}

	public MarketingObjectResponse deleteContact(String contact) throws Exception {
		return object("DELETE", "/contacts/" + segment(contact, "contact"), null);
	}

	public MarketingObjectResponse restoreContact(String contact) throws Exception {
		return object("POST", "/contacts/" + segment(contact, "contact") + "/restore", null);
	}

	public MarketingListResponse listContactSegments(String contact, MarketingListRequest request) throws Exception {
		return list("/contacts/" + segment(contact, "contact") + "/segments", request);
	}

	public MarketingObjectResponse addContactToSegment(String contact, String segmentId) throws Exception {
		return object("POST",
				"/contacts/" + segment(contact, "contact") + "/segments/" + segment(segmentId, "segmentId"), null);
	}

	public MarketingObjectResponse removeContactFromSegment(String contact, String segmentId) throws Exception {
		return object("DELETE",
				"/contacts/" + segment(contact, "contact") + "/segments/" + segment(segmentId, "segmentId"), null);
	}

	public MarketingListResponse listContactTopics(String contact, MarketingListRequest request) throws Exception {
		return list("/contacts/" + segment(contact, "contact") + "/topics", request);
	}

	public MarketingObjectResponse updateContactTopics(String contact, Map<String, Object> topics) throws Exception {
		return object("PATCH", "/contacts/" + segment(contact, "contact") + "/topics", required(topics, "topics"));
	}

	public MarketingListResponse listContactActivity(String contact, MarketingListRequest request) throws Exception {
		return list("/contacts/" + segment(contact, "contact") + "/activity", request);
	}

	public JsonNode getContactEngagement(String contact) throws Exception {
		return call("GET", "/contacts/" + segment(contact, "contact") + "/engagement", null);
	}

	public MarketingListResponse listContactConsentHistory(String contact, MarketingListRequest request)
			throws Exception {
		return list("/contacts/" + segment(contact, "contact") + "/consent-history", request);
	}

	public MarketingListResponse listContactProperties(MarketingListRequest request) throws Exception {
		return list("/contact-properties", request);
	}

	public MarketingObjectResponse createContactProperty(Map<String, Object> property) throws Exception {
		return object("POST", "/contact-properties", required(property, "property"));
	}

	public JsonNode getContactProperty(String id) throws Exception {
		return call("GET", "/contact-properties/" + segment(id, "id"), null);
	}

	public MarketingObjectResponse updateContactProperty(String id, Map<String, Object> changes) throws Exception {
		return object("PATCH", "/contact-properties/" + segment(id, "id"), required(changes, "changes"));
	}

	public MarketingObjectResponse deleteContactProperty(String id) throws Exception {
		return object("DELETE", "/contact-properties/" + segment(id, "id"), null);
	}

	public MarketingListResponse listContactImports(MarketingListRequest request) throws Exception {
		return list("/contacts/imports", request);
	}

	public JsonNode createContactImport(Map<String, Object> contactImport) throws Exception {
		return call("POST", "/contacts/imports", required(contactImport, "contactImport"));
	}

	public JsonNode getContactImport(String id) throws Exception {
		return call("GET", "/contacts/imports/" + segment(id, "id"), null);
	}

	public JsonNode previewContactImport(String id) throws Exception {
		return call("GET", "/contacts/imports/" + segment(id, "id") + "/preview", null);
	}

	public JsonNode startContactImport(String id, Map<String, Object> start) throws Exception {
		return call("POST", "/contacts/imports/" + segment(id, "id") + "/start", required(start, "start"));
	}

	public MarketingListResponse listSegments(MarketingListRequest request) throws Exception {
		return list("/segments", request);
	}

	public MarketingObjectResponse createSegment(Map<String, Object> segment) throws Exception {
		return object("POST", "/segments", required(segment, "segment"));
	}

	public JsonNode previewSegment(Map<String, Object> preview) throws Exception {
		return call("POST", "/segments/preview", required(preview, "preview"));
	}

	public JsonNode getSegmentMetrics(Map<String, Object> params) throws Exception {
		return call("GET", "/segments/metrics" + query(params), null);
	}

	public JsonNode getSegment(String id) throws Exception {
		return call("GET", "/segments/" + segment(id, "id"), null);
	}

	public MarketingObjectResponse updateSegment(String id, Map<String, Object> changes) throws Exception {
		return object("PATCH", "/segments/" + segment(id, "id"), required(changes, "changes"));
	}

	public MarketingObjectResponse deleteSegment(String id) throws Exception {
		return object("DELETE", "/segments/" + segment(id, "id"), null);
	}

	public MarketingListResponse listSegmentContacts(String id, MarketingListRequest request) throws Exception {
		return list("/segments/" + segment(id, "id") + "/contacts", request);
	}

	public MarketingObjectResponse linkFormToSegment(String id, String formId) throws Exception {
		if (formId == null || formId.trim().isEmpty()) {
			throw new PauboxEmailApiException("formId cannot be null or empty.");
		}
		Map<String, Object> body = new LinkedHashMap<String, Object>();
		body.put("form_id", formId);
		return object("POST", "/segments/" + segment(id, "id") + "/forms", body);
	}

	public MarketingObjectResponse unlinkFormFromSegment(String id, String formId) throws Exception {
		return object("DELETE", "/segments/" + segment(id, "id") + "/forms/" + segment(formId, "formId"), null);
	}

	public MarketingListResponse listTopics(MarketingListRequest request) throws Exception {
		return list("/topics", request);
	}

	public MarketingObjectResponse createTopic(Map<String, Object> topic) throws Exception {
		return object("POST", "/topics", required(topic, "topic"));
	}

	public JsonNode getTopic(String id) throws Exception {
		return call("GET", "/topics/" + segment(id, "id"), null);
	}

	public MarketingObjectResponse updateTopic(String id, Map<String, Object> changes) throws Exception {
		return object("PATCH", "/topics/" + segment(id, "id"), required(changes, "changes"));
	}

	public MarketingObjectResponse deleteTopic(String id) throws Exception {
		return object("DELETE", "/topics/" + segment(id, "id"), null);
	}

	public MarketingListResponse listEvents(MarketingListRequest request) throws Exception {
		return list("/events", request);
	}

	public MarketingObjectResponse createEvent(Map<String, Object> event) throws Exception {
		return object("POST", "/events", required(event, "event"));
	}

	public JsonNode sendEvent(Map<String, Object> event) throws Exception {
		return call("POST", "/events/send", required(event, "event"));
	}

	public JsonNode getEvent(String event) throws Exception {
		return call("GET", "/events/" + segment(event, "event"), null);
	}

	public MarketingObjectResponse updateEvent(String event, Map<String, Object> changes) throws Exception {
		return object("PATCH", "/events/" + segment(event, "event"), required(changes, "changes"));
	}

	public MarketingObjectResponse deleteEvent(String event) throws Exception {
		return object("DELETE", "/events/" + segment(event, "event"), null);
	}

	public MarketingListResponse listBroadcasts(MarketingListRequest request) throws Exception {
		return list("/broadcasts", request);
	}

	public MarketingObjectResponse createBroadcast(Map<String, Object> broadcast) throws Exception {
		return object("POST", "/broadcasts", required(broadcast, "broadcast"));
	}

	public JsonNode getBroadcastMetrics(Map<String, Object> params) throws Exception {
		return call("GET", "/broadcasts/metrics" + query(params), null);
	}

	public JsonNode getBroadcast(String id) throws Exception {
		return call("GET", "/broadcasts/" + segment(id, "id"), null);
	}

	public MarketingObjectResponse updateBroadcast(String id, Map<String, Object> changes) throws Exception {
		return object("PATCH", "/broadcasts/" + segment(id, "id"), required(changes, "changes"));
	}

	public MarketingObjectResponse deleteBroadcast(String id) throws Exception {
		return object("DELETE", "/broadcasts/" + segment(id, "id"), null);
	}

	public MarketingObjectResponse duplicateBroadcast(String id) throws Exception {
		return object("POST", "/broadcasts/" + segment(id, "id") + "/duplicate", null);
	}

	public JsonNode getBroadcastAudience(String id) throws Exception {
		return call("GET", "/broadcasts/" + segment(id, "id") + "/audience", null);
	}

	public JsonNode previewBroadcast(String id, Map<String, Object> preview) throws Exception {
		return call("POST", "/broadcasts/" + segment(id, "id") + "/preview", preview);
	}

	public JsonNode testBroadcast(String id, Map<String, Object> test) throws Exception {
		return call("POST", "/broadcasts/" + segment(id, "id") + "/test", required(test, "test"));
	}

	public JsonNode sendBroadcast(String id, Map<String, Object> send) throws Exception {
		return call("POST", "/broadcasts/" + segment(id, "id") + "/send", send);
	}

	public JsonNode cancelBroadcast(String id) throws Exception {
		return call("POST", "/broadcasts/" + segment(id, "id") + "/cancel", null);
	}

	public MarketingListResponse listBroadcastRecipients(String id, String type, MarketingListRequest request)
			throws Exception {
		String path = "/broadcasts/" + segment(id, "id") + "/recipients";
		if (type == null || type.trim().isEmpty()) {
			throw new PauboxEmailApiException("type cannot be null or empty.");
		}
		if (request != null && request.getParams() != null && request.getParams().containsKey("type")) {
			throw new PauboxEmailApiException("type is a method argument; do not also set it as a param.");
		}
		return list(path, Collections.<String, Object>singletonMap("type", type), request);
	}

	public MarketingListResponse listBroadcastClickedLinks(String id, MarketingListRequest request)
			throws Exception {
		return list("/broadcasts/" + segment(id, "id") + "/clicked-links", request);
	}

	public MarketingListResponse listAutomations(MarketingListRequest request) throws Exception {
		return list("/automations", request);
	}

	public MarketingObjectResponse createAutomation(Map<String, Object> automation) throws Exception {
		return object("POST", "/automations", required(automation, "automation"));
	}

	public JsonNode getAutomationMetrics(Map<String, Object> params) throws Exception {
		return call("GET", "/automations/metrics" + query(params), null);
	}

	public JsonNode getAutomation(String id) throws Exception {
		return call("GET", "/automations/" + segment(id, "id"), null);
	}

	public MarketingObjectResponse updateAutomation(String id, Map<String, Object> changes) throws Exception {
		return object("PATCH", "/automations/" + segment(id, "id"), required(changes, "changes"));
	}

	public MarketingObjectResponse deleteAutomation(String id) throws Exception {
		return object("DELETE", "/automations/" + segment(id, "id"), null);
	}

	public MarketingObjectResponse duplicateAutomation(String id) throws Exception {
		return object("POST", "/automations/" + segment(id, "id") + "/duplicate", null);
	}

	public JsonNode stopAutomation(String id, Map<String, Object> stop) throws Exception {
		return call("POST", "/automations/" + segment(id, "id") + "/stop", stop);
	}

	public MarketingListResponse listAutomationRuns(String id, MarketingListRequest request) throws Exception {
		return list("/automations/" + segment(id, "id") + "/runs", request);
	}

	public JsonNode getAutomationRun(String id, String runId) throws Exception {
		return call("GET", "/automations/" + segment(id, "id") + "/runs/" + segment(runId, "runId"), null);
	}

	public MarketingListResponse listExports(MarketingListRequest request) throws Exception {
		return list("/exports", request);
	}

	public JsonNode createExport(Map<String, Object> export) throws Exception {
		return call("POST", "/exports", required(export, "export"));
	}

	public JsonNode getExport(String id) throws Exception {
		return call("GET", "/exports/" + segment(id, "id"), null);
	}

	public MarketingListResponse listAuditLog(MarketingListRequest request) throws Exception {
		return list("/audit-log", request);
	}

	public JsonNode getSettings() throws Exception {
		return call("GET", "/settings", null);
	}

	public JsonNode updateSettings(Map<String, Object> changes) throws Exception {
		return call("PATCH", "/settings", required(changes, "changes"));
	}

	public MarketingListResponse listTemplates(MarketingListRequest request) throws Exception {
		return list("/templates", request);
	}

	public JsonNode createTemplate(Map<String, Object> template) throws Exception {
		return call("POST", "/templates", required(template, "template"));
	}

	public JsonNode getTemplate(String template) throws Exception {
		return call("GET", "/templates/" + segment(template, "template"), null);
	}

	public JsonNode updateTemplate(String template, Map<String, Object> changes) throws Exception {
		return call("PATCH", "/templates/" + segment(template, "template"), required(changes, "changes"));
	}

	public MarketingObjectResponse deleteTemplate(String template) throws Exception {
		return object("DELETE", "/templates/" + segment(template, "template"), null);
	}

	public JsonNode publishTemplate(String template) throws Exception {
		return call("POST", "/templates/" + segment(template, "template") + "/publish", null);
	}

	public JsonNode duplicateTemplate(String template) throws Exception {
		return call("POST", "/templates/" + segment(template, "template") + "/duplicate", null);
	}

	public JsonNode renderTemplate(String template, Map<String, Object> render) throws Exception {
		return call("POST", "/templates/" + segment(template, "template") + "/render", required(render, "render"));
	}

	public JsonNode revertTemplate(String template, String versionId) throws Exception {
		if (versionId == null || versionId.trim().isEmpty()) {
			throw new PauboxEmailApiException("versionId cannot be null or empty.");
		}
		Map<String, Object> body = new LinkedHashMap<String, Object>();
		body.put("version_id", versionId);
		return call("POST", "/templates/" + segment(template, "template") + "/revert", body);
	}

	public MarketingListResponse listTemplateVersions(String template, MarketingListRequest request)
			throws Exception {
		return list("/templates/" + segment(template, "template") + "/versions", request);
	}

	public JsonNode getTemplateVersion(String template, String versionId) throws Exception {
		return call("GET",
				"/templates/" + segment(template, "template") + "/versions/" + segment(versionId, "versionId"), null);
	}

	public MarketingListResponse listTemplateFolders(MarketingListRequest request) throws Exception {
		return list("/template-folders", request);
	}

	public JsonNode createTemplateFolder(Map<String, Object> folder) throws Exception {
		return call("POST", "/template-folders", required(folder, "folder"));
	}

	public JsonNode getTemplateFolder(String id) throws Exception {
		return call("GET", "/template-folders/" + segment(id, "id"), null);
	}

	public JsonNode updateTemplateFolder(String id, Map<String, Object> changes) throws Exception {
		return call("PATCH", "/template-folders/" + segment(id, "id"), required(changes, "changes"));
	}

	public MarketingObjectResponse deleteTemplateFolder(String id) throws Exception {
		return object("DELETE", "/template-folders/" + segment(id, "id"), null);
	}

	public MarketingListResponse listSuppressions(MarketingListRequest request) throws Exception {
		return list("/suppressions", request);
	}

	public JsonNode createSuppression(Map<String, Object> suppression) throws Exception {
		return call("POST", "/suppressions", required(suppression, "suppression"));
	}

	public JsonNode getSuppression(String suppression) throws Exception {
		return call("GET", "/suppressions/" + segment(suppression, "suppression"), null);
	}

	public MarketingObjectResponse deleteSuppression(String suppression) throws Exception {
		return object("DELETE", "/suppressions/" + segment(suppression, "suppression"), null);
	}

	public JsonNode addSuppressions(List<String> emails) throws Exception {
		return call("POST", "/suppressions/batch/add", batch("emails", emails));
	}

	public JsonNode removeSuppressions(List<String> emails) throws Exception {
		return call("POST", "/suppressions/batch/remove", batch("emails", emails));
	}

	public JsonNode removeSuppressionsByIds(List<String> ids) throws Exception {
		return call("POST", "/suppressions/batch/remove", batch("ids", ids));
	}

	private MarketingListResponse list(String path, MarketingListRequest request) throws Exception {
		return list(path, Collections.<String, Object>emptyMap(), request);
	}

	private MarketingListResponse list(String path, Map<String, Object> fixed, MarketingListRequest request)
			throws Exception {
		Map<String, Object> params = new LinkedHashMap<String, Object>(fixed);
		if (request != null) {
			params.put("limit", request.getLimit());
			params.put("after", request.getAfter());
			params.put("before", request.getBefore());
			if (request.getParams() != null) {
				params.putAll(request.getParams());
			}
		}
		JsonNode node = call("GET", path + query(params), null);
		return mapper().treeToValue(node, MarketingListResponse.class);
	}

	private MarketingObjectResponse object(String method, String path, Object body) throws Exception {
		JsonNode node = call(method, path, body);
		return mapper().treeToValue(node, MarketingObjectResponse.class);
	}

	private JsonNode call(String method, String path, Object body) throws Exception {
		String url = baseUrl + path;
		String auth = authorizationHeader();
		ApiResponse response;
		if ("GET".equals(method)) {
			response = transport.get(url, auth);
		} else if ("DELETE".equals(method)) {
			response = transport.delete(url, auth);
		} else {
			String requestBody = body == null ? "{}" : mapper().writeValueAsString(body);
			if ("PATCH".equals(method)) {
				response = transport.patch(url, auth, requestBody);
			} else {
				response = transport.post(url, auth, requestBody);
			}
		}

		int status = response.getStatusCode();
		String responseBody = response.getBody() == null ? "" : response.getBody();
		if (status < 200 || status > 299) {
			throw error(method, path, status, responseBody);
		}
		if (responseBody.trim().isEmpty()) {
			return mapper().createObjectNode();
		}
		return mapper().readTree(responseBody);
	}

	private PauboxEmailApiException error(String method, String path, int status, String responseBody) {
		String name = null;
		String message = null;
		try {
			JsonNode root = mapper().readTree(responseBody);
			if (root != null && root.isObject()) {
				if (root.hasNonNull("name")) {
					name = root.get("name").asText();
				}
				if (root.hasNonNull("message")) {
					message = root.get("message").asText();
				}
				JsonNode first = root.path("errors").path(0);
				if (first.isObject()) {
					if (name == null && first.hasNonNull("title")) {
						name = first.get("title").asText();
					}
					if (message == null && first.hasNonNull("details")) {
						message = first.get("details").asText();
					}
				}
			}
		} catch (IOException ignored) {
		}

		String url = baseUrl + redact(path);
		StringBuilder text = new StringBuilder(method + " " + url + " failed: HTTP " + status);
		if (name != null) {
			text.append(" ").append(name);
		}
		if (message != null) {
			text.append(": ").append(message);
		}
		return new PauboxEmailApiException(text.toString(), status, name, url, responseBody);
	}

	private String authorizationHeader() throws PauboxEmailApiException {
		if (apiKey == null || apiKey.trim().isEmpty()) {
			throw new PauboxEmailApiException("An API key is required. Construct MarketingService with an Email API key, "
					+ "or set Constants.API_KEY.");
		}
		return "Token token=" + apiKey;
	}

	private static Map<String, Object> required(Map<String, Object> body, String name)
			throws PauboxEmailApiException {
		if (body == null) {
			throw new PauboxEmailApiException(name + " cannot be null.");
		}
		return body;
	}

	private static String redact(String path) {
		int query = path.indexOf('?');
		String bare = query < 0 ? path : path.substring(0, query);
		StringBuilder redacted = new StringBuilder();
		for (String part : bare.split("/", -1)) {
			if (part.isEmpty()) {
				continue;
			}
			redacted.append('/').append(PATH_LITERALS.contains(part) ? part : REDACTED);
		}
		return redacted.toString();
	}

	private static Map<String, Object> batch(String key, List<String> values) throws PauboxEmailApiException {
		if (values == null || values.isEmpty()) {
			throw new PauboxEmailApiException(key + " cannot be null or empty.");
		}
		return Collections.<String, Object>singletonMap(key, values);
	}

	private static String segment(String value, String name) throws Exception {
		if (value == null || value.trim().isEmpty()) {
			throw new PauboxEmailApiException(name + " cannot be null or empty.");
		}
		if (".".equals(value) || "..".equals(value)) {
			throw new PauboxEmailApiException(name + " is not a valid path segment: " + value);
		}
		return URLEncoder.encode(value, "UTF-8").replace("+", "%20");
	}

	private static String query(Map<String, Object> params) throws Exception {
		if (params == null) {
			return "";
		}
		StringBuilder query = new StringBuilder();
		for (Map.Entry<String, Object> param : params.entrySet()) {
			Object value = param.getValue();
			if (value == null) {
				continue;
			}
			String text;
			if (value instanceof Collection) {
				StringBuilder joined = new StringBuilder();
				for (Object item : (Collection<?>) value) {
					if (joined.length() > 0) {
						joined.append(",");
					}
					joined.append(URLEncoder.encode(String.valueOf(item), "UTF-8"));
				}
				text = joined.toString();
			} else {
				text = URLEncoder.encode(String.valueOf(value), "UTF-8");
			}
			query.append(query.length() == 0 ? "?" : "&");
			query.append(URLEncoder.encode(param.getKey(), "UTF-8")).append("=").append(text);
		}
		return query.toString();
	}

	private static String normalizeBaseUrl(String baseUrl) {
		if (baseUrl == null || baseUrl.trim().isEmpty()) {
			return EMAIL_API_URL;
		}
		return baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
	}

	private static ObjectMapper mapper() {
		ObjectMapper mapper = new ObjectMapper();
		mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
		return mapper;
	}
}

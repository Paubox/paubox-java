package test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.paubox.common.PauboxEmailApiException;
import com.paubox.data.MarketingListRequest;
import com.paubox.data.MarketingListResponse;
import com.paubox.data.MarketingObjectResponse;
import com.paubox.service.ApiResponse;
import com.paubox.service.MarketingService;
import com.paubox.service.WebhookTransport;

public class MarketingServiceTest {

	private static final String BASE = "https://api.paubox.com/v1/email";
	private static final String ID = "0192f0c4-7a7e-7c1a-9f3e-5b6d7e8f9a0b";
	private static final String OTHER_ID = "0192f0c4-7a7e-7c1a-9f3e-5b6d7e8f9a0c";
	private static final String REF = "{\"object\":\"contact\",\"id\":\"" + ID + "\"}";
	private static final String EMPTY_LIST = "{\"object\":\"list\",\"has_more\":false,\"data\":[]}";

	private static class RecordingTransport implements WebhookTransport {
		final List<String> verbs = new ArrayList<String>();
		final List<String> urls = new ArrayList<String>();
		final List<String> auths = new ArrayList<String>();
		final List<String> bodies = new ArrayList<String>();
		private final ApiResponse response;

		RecordingTransport(int status, String body) {
			this.response = new ApiResponse(status, body);
		}

		public ApiResponse get(String url, String auth) {
			return record("GET", url, auth, null);
		}

		public ApiResponse post(String url, String auth, String body) {
			return record("POST", url, auth, body);
		}

		public ApiResponse patch(String url, String auth, String body) {
			return record("PATCH", url, auth, body);
		}

		public ApiResponse delete(String url, String auth) {
			return record("DELETE", url, auth, null);
		}

		private ApiResponse record(String verb, String url, String auth, String body) {
			verbs.add(verb);
			urls.add(url);
			auths.add(auth);
			bodies.add(body);
			return response;
		}
	}

	private static MarketingService service(RecordingTransport transport) {
		return new MarketingService("test-key", BASE, transport);
	}

	private static Map<String, Object> body(Object... pairs) {
		Map<String, Object> map = new LinkedHashMap<String, Object>();
		for (int i = 0; i < pairs.length; i += 2) {
			map.put((String) pairs[i], pairs[i + 1]);
		}
		return map;
	}

	private static JsonNode json(String text) throws Exception {
		return new ObjectMapper().readTree(text);
	}

	private static void assertCall(RecordingTransport transport, String verb, String path) {
		assertEquals(verb, transport.verbs.get(transport.verbs.size() - 1));
		assertEquals(BASE + path, transport.urls.get(transport.urls.size() - 1));
	}

	@Test
	public void sendsTheEmailApiTokenHeaderToTheV1EmailBase() throws Exception {
		RecordingTransport transport = new RecordingTransport(200, EMPTY_LIST);

		new MarketingService("test-key", null, transport).listContacts(null);

		assertEquals("GET", transport.verbs.get(0));
		assertEquals(BASE + "/contacts", transport.urls.get(0));
		assertEquals("Token token=test-key", transport.auths.get(0));
	}

	@Test
	public void trailingSlashOnTheBaseUrlIsDropped() throws Exception {
		RecordingTransport transport = new RecordingTransport(200, EMPTY_LIST);

		new MarketingService("test-key", BASE + "/", transport).listTopics(null);

		assertEquals(BASE + "/topics", transport.urls.get(0));
	}

	@Test
	public void missingApiKeyFailsBeforeAnyRequest() throws Exception {
		RecordingTransport transport = new RecordingTransport(200, EMPTY_LIST);
		try {
			new MarketingService("  ", BASE, transport).listContacts(null);
			fail("Expected PauboxEmailApiException");
		} catch (PauboxEmailApiException e) {
			assertEquals(0, e.getStatusCode());
			assertTrue(transport.urls.isEmpty());
		}
	}

	@Test
	public void listParsesTheEnvelope() throws Exception {
		RecordingTransport transport = new RecordingTransport(200,
				"{\"object\":\"list\",\"has_more\":true,\"data\":[{\"object\":\"contact\",\"id\":\"" + ID
						+ "\",\"email\":\"jane@example.com\"}]}");

		MarketingListResponse page = service(transport).listContacts(null);

		assertEquals("list", page.getObject());
		assertTrue(page.isHasMore());
		assertEquals(1, page.getData().size());
		assertEquals("jane@example.com", page.getData().get(0).get("email").asText());
	}

	@Test
	public void listSendsPagingAndFilters() throws Exception {
		RecordingTransport transport = new RecordingTransport(200, EMPTY_LIST);
		MarketingListRequest request = new MarketingListRequest();
		request.setLimit(100);
		request.setAfter(ID);
		request.setParam("search", "jane smith").setParam("status", Arrays.asList("subscribed", "unsubscribed"));

		service(transport).listContacts(request);

		assertEquals(BASE + "/contacts?limit=100&after=" + ID + "&search=jane+smith&status=subscribed,unsubscribed", transport.urls.get(0));
	}

	@Test
	public void listSendsBeforeAndOmitsUnsetParams() throws Exception {
		RecordingTransport transport = new RecordingTransport(200, EMPTY_LIST);
		MarketingListRequest request = new MarketingListRequest();
		request.setBefore(ID);
		request.setParam("deleted", null);

		service(transport).listContacts(request);

		assertEquals(BASE + "/contacts?before=" + ID, transport.urls.get(0));
	}

	@Test
	public void deleteReturnsTheDeletedEnvelope() throws Exception {
		RecordingTransport transport = new RecordingTransport(200,
				"{\"object\":\"contact\",\"id\":\"" + ID + "\",\"deleted\":true}");

		MarketingObjectResponse deleted = service(transport).deleteContact(ID);

		assertCall(transport, "DELETE", "/contacts/" + ID);
		assertEquals("contact", deleted.getObject());
		assertEquals(ID, deleted.getId());
		assertTrue(deleted.isDeleted());
	}

	@Test
	public void errorsMapOntoTheExceptionKeepingName() throws Exception {
		String error = "{\"statusCode\":409,\"name\":\"conflict\",\"message\":\"a contact with that email exists\"}";
		RecordingTransport transport = new RecordingTransport(409, error);
		try {
			service(transport).createContact(body("email", "jane@example.com"));
			fail("Expected PauboxEmailApiException");
		} catch (PauboxEmailApiException e) {
			assertEquals(409, e.getStatusCode());
			assertEquals("conflict", e.getName());
			assertEquals(BASE + "/contacts", e.getUrl());
			assertEquals(error, e.getResponseBody());
			assertTrue(e.getMessage().contains("conflict"));
			assertTrue(e.getMessage().contains("a contact with that email exists"));
		}
	}

	@Test
	public void nonJsonErrorKeepsTheStatusAndBody() throws Exception {
		RecordingTransport transport = new RecordingTransport(502, "<html>Bad Gateway</html>");
		try {
			service(transport).getSettings();
			fail("Expected PauboxEmailApiException");
		} catch (PauboxEmailApiException e) {
			assertEquals(502, e.getStatusCode());
			assertNull(e.getName());
			assertEquals("<html>Bad Gateway</html>", e.getResponseBody());
		}
	}

	@Test
	public void contactsAreAddressableByEmail() throws Exception {
		RecordingTransport transport = new RecordingTransport(200,
				"{\"object\":\"contact\",\"id\":\"" + ID + "\",\"email\":\"jane+news@example.com\"}");

		JsonNode contact = service(transport).getContact("jane+news@example.com");

		assertCall(transport, "GET", "/contacts/jane%2Bnews%40example.com");
		assertEquals(ID, contact.get("id").asText());
	}

	@Test
	public void pathSegmentsCannotEscapeTheResource() throws Exception {
		RecordingTransport transport = new RecordingTransport(200, REF);
		for (String bad : new String[] { null, "", "..", "." }) {
			try {
				service(transport).getContact(bad);
				fail("Expected PauboxEmailApiException for " + bad);
			} catch (PauboxEmailApiException expected) {
			}
		}
		service(transport).getContact("../settings");
		assertCall(transport, "GET", "/contacts/..%2Fsettings");
	}

	@Test
	public void contactCrudAndMembership() throws Exception {
		RecordingTransport transport = new RecordingTransport(200, REF);
		MarketingService marketing = service(transport);

		MarketingObjectResponse created = marketing.createContact(body("email", "jane@example.com"));
		assertCall(transport, "POST", "/contacts");
		assertEquals(json("{\"email\":\"jane@example.com\"}"), json(transport.bodies.get(0)));
		assertEquals(ID, created.getId());

		Map<String, Object> properties = new LinkedHashMap<String, Object>();
		properties.put("plan", "pro");
		properties.put("legacy", null);
		marketing.updateContact(ID, body("properties", properties));
		assertCall(transport, "PATCH", "/contacts/" + ID);
		assertEquals(json("{\"properties\":{\"plan\":\"pro\",\"legacy\":null}}"), json(transport.bodies.get(1)));

		marketing.restoreContact(ID);
		assertCall(transport, "POST", "/contacts/" + ID + "/restore");
		marketing.listContactSegments(ID, null);
		assertCall(transport, "GET", "/contacts/" + ID + "/segments");
		marketing.addContactToSegment(ID, OTHER_ID);
		assertCall(transport, "POST", "/contacts/" + ID + "/segments/" + OTHER_ID);
		marketing.removeContactFromSegment(ID, OTHER_ID);
		assertCall(transport, "DELETE", "/contacts/" + ID + "/segments/" + OTHER_ID);
		marketing.listContactTopics(ID, null);
		assertCall(transport, "GET", "/contacts/" + ID + "/topics");
		marketing.updateContactTopics(ID, body("topics", Arrays.asList(body("id", OTHER_ID, "subscription", "opt_out"))));
		assertCall(transport, "PATCH", "/contacts/" + ID + "/topics");
		assertEquals(json("{\"topics\":[{\"id\":\"" + OTHER_ID + "\",\"subscription\":\"opt_out\"}]}"),
				json(transport.bodies.get(transport.bodies.size() - 1)));
		marketing.listContactActivity(ID, new MarketingListRequest().setParam("type", "opened"));
		assertCall(transport, "GET", "/contacts/" + ID + "/activity?type=opened");
		marketing.getContactEngagement(ID);
		assertCall(transport, "GET", "/contacts/" + ID + "/engagement");
		marketing.listContactConsentHistory(ID, null);
		assertCall(transport, "GET", "/contacts/" + ID + "/consent-history");
	}

	@Test
	public void contactProperties() throws Exception {
		RecordingTransport transport = new RecordingTransport(200, REF);
		MarketingService marketing = service(transport);

		marketing.listContactProperties(null);
		assertCall(transport, "GET", "/contact-properties");
		marketing.createContactProperty(body("key", "plan", "type", "string"));
		assertCall(transport, "POST", "/contact-properties");
		marketing.getContactProperty(ID);
		assertCall(transport, "GET", "/contact-properties/" + ID);
		marketing.updateContactProperty(ID, body("label", "Plan"));
		assertCall(transport, "PATCH", "/contact-properties/" + ID);
		marketing.deleteContactProperty(ID);
		assertCall(transport, "DELETE", "/contact-properties/" + ID);
	}

	@Test
	public void contactImports() throws Exception {
		RecordingTransport transport = new RecordingTransport(201,
				"{\"object\":\"contact_import\",\"id\":\"" + ID + "\",\"status\":\"awaiting_upload\","
						+ "\"upload\":{\"url\":\"https://uploads.example.com/x\",\"method\":\"PUT\"}}");
		MarketingService marketing = service(transport);

		JsonNode created = marketing.createContactImport(
				body("file_name", "contacts.csv", "content_type", "text/csv", "size_bytes", 48213));
		assertCall(transport, "POST", "/contacts/imports");
		assertEquals("awaiting_upload", created.get("status").asText());
		assertEquals("PUT", created.get("upload").get("method").asText());

		marketing.listContactImports(new MarketingListRequest().setParam("status", "completed"));
		assertCall(transport, "GET", "/contacts/imports?status=completed");
		marketing.getContactImport(ID);
		assertCall(transport, "GET", "/contacts/imports/" + ID);
		marketing.previewContactImport(ID);
		assertCall(transport, "GET", "/contacts/imports/" + ID + "/preview");
		marketing.startContactImport(ID, body("column_map", body("email", "Email"), "on_conflict", "upsert"));
		assertCall(transport, "POST", "/contacts/imports/" + ID + "/start");
	}

	@Test
	public void segments() throws Exception {
		RecordingTransport transport = new RecordingTransport(200, REF);
		MarketingService marketing = service(transport);

		marketing.listSegments(null);
		assertCall(transport, "GET", "/segments");
		marketing.createSegment(body("name", "Pro plan"));
		assertCall(transport, "POST", "/segments");
		marketing.previewSegment(body("filter", body("type", "and", "rules", new ArrayList<Object>())));
		assertCall(transport, "POST", "/segments/preview");
		marketing.getSegmentMetrics(body("dimensions", Arrays.asList("segment"), "segment_id", Arrays.asList(ID, OTHER_ID)));
		assertCall(transport, "GET", "/segments/metrics?dimensions=segment&segment_id=" + ID + "," + OTHER_ID);
		marketing.getSegment(ID);
		assertCall(transport, "GET", "/segments/" + ID);
		marketing.updateSegment(ID, body("name", "Pro"));
		assertCall(transport, "PATCH", "/segments/" + ID);
		marketing.deleteSegment(ID);
		assertCall(transport, "DELETE", "/segments/" + ID);
		marketing.listSegmentContacts(ID, null);
		assertCall(transport, "GET", "/segments/" + ID + "/contacts");
	}

	@Test
	public void linkingAFormToASegment() throws Exception {
		RecordingTransport transport = new RecordingTransport(200, "{\"object\":\"segment\",\"id\":\"" + ID + "\"}");
		MarketingService marketing = service(transport);

		MarketingObjectResponse linked = marketing.linkFormToSegment(ID, "form-123");
		assertCall(transport, "POST", "/segments/" + ID + "/forms");
		assertEquals(json("{\"form_id\":\"form-123\"}"), json(transport.bodies.get(0)));
		assertEquals("segment", linked.getObject());

		marketing.unlinkFormFromSegment(ID, "form-123");
		assertCall(transport, "DELETE", "/segments/" + ID + "/forms/form-123");
	}

	@Test
	public void topics() throws Exception {
		RecordingTransport transport = new RecordingTransport(200, REF);
		MarketingService marketing = service(transport);

		marketing.listTopics(null);
		assertCall(transport, "GET", "/topics");
		marketing.createTopic(body("name", "Product news", "default_subscription", "opt_in"));
		assertCall(transport, "POST", "/topics");
		marketing.getTopic(ID);
		assertCall(transport, "GET", "/topics/" + ID);
		marketing.updateTopic(ID, body("name", "News"));
		assertCall(transport, "PATCH", "/topics/" + ID);
		marketing.deleteTopic(ID);
		assertCall(transport, "DELETE", "/topics/" + ID);
	}

	@Test
	public void events() throws Exception {
		RecordingTransport transport = new RecordingTransport(202,
				"{\"object\":\"event\",\"event\":\"plan_upgraded\",\"contact_id\":\"" + ID + "\"}");
		MarketingService marketing = service(transport);

		JsonNode sent = marketing.sendEvent(body("event", "plan_upgraded", "email", "jane@example.com"));
		assertCall(transport, "POST", "/events/send");
		assertEquals(ID, sent.get("contact_id").asText());

		marketing.listEvents(new MarketingListRequest().setParam("system", true));
		assertCall(transport, "GET", "/events?system=true");
		marketing.createEvent(body("name", "plan_upgraded"));
		assertCall(transport, "POST", "/events");
		marketing.getEvent("plan_upgraded");
		assertCall(transport, "GET", "/events/plan_upgraded");
		marketing.updateEvent("plan_upgraded", body("schema", body("plan", "string")));
		assertCall(transport, "PATCH", "/events/plan_upgraded");
		marketing.deleteEvent("plan_upgraded");
		assertCall(transport, "DELETE", "/events/plan_upgraded");
	}

	@Test
	public void broadcasts() throws Exception {
		RecordingTransport transport = new RecordingTransport(200,
				"{\"object\":\"broadcast\",\"id\":\"" + ID + "\",\"status\":\"scheduled\"}");
		MarketingService marketing = service(transport);

		marketing.listBroadcasts(new MarketingListRequest().setParam("status", "draft"));
		assertCall(transport, "GET", "/broadcasts?status=draft");
		marketing.createBroadcast(body("name", "October update"));
		assertCall(transport, "POST", "/broadcasts");
		marketing.getBroadcastMetrics(body("start_date", "2026-10-01", "broadcast_id", Arrays.asList(ID)));
		assertCall(transport, "GET", "/broadcasts/metrics?start_date=2026-10-01&broadcast_id=" + ID);
		marketing.getBroadcast(ID);
		assertCall(transport, "GET", "/broadcasts/" + ID);
		marketing.updateBroadcast(ID, body("subject", "New"));
		assertCall(transport, "PATCH", "/broadcasts/" + ID);
		marketing.deleteBroadcast(ID);
		assertCall(transport, "DELETE", "/broadcasts/" + ID);
		marketing.duplicateBroadcast(ID);
		assertCall(transport, "POST", "/broadcasts/" + ID + "/duplicate");
		marketing.getBroadcastAudience(ID);
		assertCall(transport, "GET", "/broadcasts/" + ID + "/audience");
		marketing.previewBroadcast(ID, null);
		assertCall(transport, "POST", "/broadcasts/" + ID + "/preview");
		assertEquals("{}", transport.bodies.get(transport.bodies.size() - 1));
		marketing.testBroadcast(ID, body("to", "qa@example.com"));
		assertCall(transport, "POST", "/broadcasts/" + ID + "/test");

		JsonNode sent = marketing.sendBroadcast(ID,
				body("scheduled_at", "in 2 hours", "expected_recipients_count", 1200));
		assertCall(transport, "POST", "/broadcasts/" + ID + "/send");
		assertEquals(json("{\"scheduled_at\":\"in 2 hours\",\"expected_recipients_count\":1200}"),
				json(transport.bodies.get(transport.bodies.size() - 1)));
		assertEquals("scheduled", sent.get("status").asText());

		marketing.cancelBroadcast(ID);
		assertCall(transport, "POST", "/broadcasts/" + ID + "/cancel");
		MarketingListRequest recipients = new MarketingListRequest();
		recipients.setLimit(10);
		recipients.setParam("email", "jane@example.com");
		marketing.listBroadcastRecipients(ID, "opened", recipients);
		assertCall(transport, "GET", "/broadcasts/" + ID + "/recipients?type=opened&limit=10&email=jane%40example.com");
		marketing.listBroadcastRecipients(ID, "clicked", null);
		assertCall(transport, "GET", "/broadcasts/" + ID + "/recipients?type=clicked");
		marketing.listBroadcastClickedLinks(ID, null);
		assertCall(transport, "GET", "/broadcasts/" + ID + "/clicked-links");
	}

	@Test
	public void automations() throws Exception {
		RecordingTransport transport = new RecordingTransport(200,
				"{\"object\":\"automation\",\"id\":\"" + ID + "\",\"status\":\"disabled\"}");
		MarketingService marketing = service(transport);

		marketing.listAutomations(null);
		assertCall(transport, "GET", "/automations");
		marketing.createAutomation(body("name", "Upgrade follow-up"));
		assertCall(transport, "POST", "/automations");
		marketing.getAutomationMetrics(body("automation_id", Arrays.asList(ID), "granularity", "weekly"));
		assertCall(transport, "GET", "/automations/metrics?automation_id=" + ID + "&granularity=weekly");
		marketing.getAutomation(ID);
		assertCall(transport, "GET", "/automations/" + ID);
		marketing.updateAutomation(ID, body("status", "enabled"));
		assertCall(transport, "PATCH", "/automations/" + ID);
		marketing.deleteAutomation(ID);
		assertCall(transport, "DELETE", "/automations/" + ID);
		marketing.duplicateAutomation(ID);
		assertCall(transport, "POST", "/automations/" + ID + "/duplicate");
		marketing.stopAutomation(ID, body("cancel_runs", true));
		assertCall(transport, "POST", "/automations/" + ID + "/stop");
		assertEquals(json("{\"cancel_runs\":true}"), json(transport.bodies.get(transport.bodies.size() - 1)));
		marketing.listAutomationRuns(ID, new MarketingListRequest().setParam("status", "running"));
		assertCall(transport, "GET", "/automations/" + ID + "/runs?status=running");
		marketing.getAutomationRun(ID, OTHER_ID);
		assertCall(transport, "GET", "/automations/" + ID + "/runs/" + OTHER_ID);
	}

	@Test
	public void exportsAuditLogAndSettings() throws Exception {
		RecordingTransport transport = new RecordingTransport(202,
				"{\"object\":\"export\",\"id\":\"" + ID + "\",\"status\":\"queued\"}");
		MarketingService marketing = service(transport);

		JsonNode export = marketing.createExport(body("type", "contacts"));
		assertCall(transport, "POST", "/exports");
		assertEquals("queued", export.get("status").asText());
		marketing.listExports(null);
		assertCall(transport, "GET", "/exports");
		marketing.getExport(ID);
		assertCall(transport, "GET", "/exports/" + ID);

		MarketingListRequest audit = new MarketingListRequest();
		audit.setLimit(50);
		audit.setParam("action", "broadcast.scheduled").setParam("start_date", "2026-10-01");
		marketing.listAuditLog(audit);
		assertCall(transport, "GET", "/audit-log?limit=50&action=broadcast.scheduled&start_date=2026-10-01");

		marketing.getSettings();
		assertCall(transport, "GET", "/settings");
		marketing.updateSettings(body("business", body("company_name", "Example")));
		assertCall(transport, "PATCH", "/settings");
	}

	@Test
	public void templatesAndFolders() throws Exception {
		RecordingTransport transport = new RecordingTransport(200,
				"{\"object\":\"template\",\"id\":\"" + ID + "\",\"name\":\"Welcome\"}");
		MarketingService marketing = service(transport);

		marketing.listTemplates(new MarketingListRequest().setParam("folder_id", OTHER_ID));
		assertCall(transport, "GET", "/templates?folder_id=" + OTHER_ID);
		JsonNode created = marketing.createTemplate(body("name", "Welcome"));
		assertCall(transport, "POST", "/templates");
		assertEquals("Welcome", created.get("name").asText());
		marketing.getTemplate("welcome-email");
		assertCall(transport, "GET", "/templates/welcome-email");
		marketing.updateTemplate(ID, body("subject", "Hi"));
		assertCall(transport, "PATCH", "/templates/" + ID);
		marketing.deleteTemplate(ID);
		assertCall(transport, "DELETE", "/templates/" + ID);
		marketing.publishTemplate(ID);
		assertCall(transport, "POST", "/templates/" + ID + "/publish");
		marketing.duplicateTemplate(ID);
		assertCall(transport, "POST", "/templates/" + ID + "/duplicate");
		marketing.renderTemplate(ID, body("variables", body("first_name", "Jane")));
		assertCall(transport, "POST", "/templates/" + ID + "/render");
		marketing.revertTemplate(ID, OTHER_ID);
		assertCall(transport, "POST", "/templates/" + ID + "/revert");
		assertEquals(json("{\"version_id\":\"" + OTHER_ID + "\"}"), json(transport.bodies.get(transport.bodies.size() - 1)));
		marketing.listTemplateVersions(ID, null);
		assertCall(transport, "GET", "/templates/" + ID + "/versions");
		marketing.getTemplateVersion(ID, OTHER_ID);
		assertCall(transport, "GET", "/templates/" + ID + "/versions/" + OTHER_ID);

		marketing.listTemplateFolders(null);
		assertCall(transport, "GET", "/template-folders");
		marketing.createTemplateFolder(body("name", "Onboarding"));
		assertCall(transport, "POST", "/template-folders");
		marketing.getTemplateFolder(ID);
		assertCall(transport, "GET", "/template-folders/" + ID);
		marketing.updateTemplateFolder(ID, body("name", "Welcome"));
		assertCall(transport, "PATCH", "/template-folders/" + ID);
		marketing.deleteTemplateFolder(ID);
		assertCall(transport, "DELETE", "/template-folders/" + ID);
	}

	@Test
	public void suppressions() throws Exception {
		RecordingTransport transport = new RecordingTransport(201,
				"{\"data\":[{\"object\":\"suppression\",\"id\":\"" + ID + "\"}]}");
		MarketingService marketing = service(transport);

		JsonNode added = marketing.addSuppressions(Arrays.asList("a@example.com", "b@example.com"));
		assertCall(transport, "POST", "/suppressions/batch/add");
		assertEquals(json("{\"emails\":[\"a@example.com\",\"b@example.com\"]}"), json(transport.bodies.get(0)));
		assertEquals(ID, added.get("data").get(0).get("id").asText());

		marketing.removeSuppressions(Arrays.asList("a@example.com"));
		assertCall(transport, "POST", "/suppressions/batch/remove");
		assertEquals(json("{\"emails\":[\"a@example.com\"]}"), json(transport.bodies.get(transport.bodies.size() - 1)));
		marketing.removeSuppressionsByIds(Arrays.asList(ID));
		assertCall(transport, "POST", "/suppressions/batch/remove");
		assertEquals(json("{\"ids\":[\"" + ID + "\"]}"), json(transport.bodies.get(transport.bodies.size() - 1)));
		marketing.listSuppressions(new MarketingListRequest().setParam("reason", "manual"));
		assertCall(transport, "GET", "/suppressions?reason=manual");
		marketing.createSuppression(body("email", "c@example.com"));
		assertCall(transport, "POST", "/suppressions");
		marketing.getSuppression("c@example.com");
		assertCall(transport, "GET", "/suppressions/c%40example.com");
		marketing.deleteSuppression(ID);
		assertCall(transport, "DELETE", "/suppressions/" + ID);

		try {
			marketing.addSuppressions(new ArrayList<String>());
			fail("Expected PauboxEmailApiException");
		} catch (PauboxEmailApiException expected) {
			assertEquals(7, transport.urls.size());
		}
		try {
			marketing.removeSuppressionsByIds(null);
			fail("Expected PauboxEmailApiException");
		} catch (PauboxEmailApiException expected) {
			assertEquals(7, transport.urls.size());
		}
	}

	@Test
	public void recipientsRequireAType() throws Exception {
		RecordingTransport transport = new RecordingTransport(200, EMPTY_LIST);
		MarketingService marketing = service(transport);
		for (String bad : new String[] { null, "", "  " }) {
			try {
				marketing.listBroadcastRecipients(ID, bad, null);
				fail("Expected PauboxEmailApiException for " + bad);
			} catch (PauboxEmailApiException expected) {
			}
		}
		try {
			marketing.listBroadcastRecipients(ID, "opened", new MarketingListRequest().setParam("type", "clicked"));
			fail("Expected PauboxEmailApiException");
		} catch (PauboxEmailApiException expected) {
		}
		assertTrue(transport.urls.isEmpty());
	}

	@Test
	public void invalidApiKeyBodyMapsNameAndMessage() throws Exception {
		String error = "{\"statusCode\":403,\"name\":\"invalid_api_key\",\"message\":\"API key is invalid\"}";
		RecordingTransport transport = new RecordingTransport(403, error);
		try {
			service(transport).listContacts(null);
			fail("Expected PauboxEmailApiException");
		} catch (PauboxEmailApiException e) {
			assertEquals(403, e.getStatusCode());
			assertEquals("invalid_api_key", e.getName());
			assertTrue(e.getMessage().endsWith("HTTP 403 invalid_api_key: API key is invalid"));
		}
	}

	@Test
	public void errorsArrayBodyFromTemplatesAndSuppressionsMapsTitleAndDetails() throws Exception {
		String error = "{\"errors\":[{\"code\":401,\"details\":\"Access token is missing or does not match endpoint username\","
				+ "\"title\":\"Invalid Access Token\"}]}";
		RecordingTransport transport = new RecordingTransport(401, error);
		MarketingService marketing = service(transport);
		for (int i = 0; i < 3; i++) {
			try {
				if (i == 0) {
					marketing.listTemplates(null);
				} else if (i == 1) {
					marketing.listTemplateFolders(null);
				} else {
					marketing.listSuppressions(null);
				}
				fail("Expected PauboxEmailApiException");
			} catch (PauboxEmailApiException e) {
				assertEquals(401, e.getStatusCode());
				assertEquals("Invalid Access Token", e.getName());
				assertTrue(e.getMessage(), e.getMessage().endsWith(
						"HTTP 401 Invalid Access Token: Access token is missing or does not match endpoint username"));
				assertEquals(error, e.getResponseBody());
			}
		}
	}

	@Test
	public void errorMessagesAndUrlsRedactPathValuesAndQueries() throws Exception {
		String error = "{\"statusCode\":404,\"name\":\"not_found\",\"message\":\"contact not found\"}";
		RecordingTransport transport = new RecordingTransport(404, error);
		MarketingService marketing = service(transport);
		try {
			marketing.listContactSegments("jane.doe@example.com", new MarketingListRequest().setParam("search", "jane"));
			fail("Expected PauboxEmailApiException");
		} catch (PauboxEmailApiException e) {
			assertTrue(transport.urls.get(0).contains("jane.doe%40example.com"));
			assertEquals(BASE + "/contacts/{redacted}/segments", e.getUrl());
			assertEquals("GET " + BASE + "/contacts/{redacted}/segments failed: HTTP 404 not_found: contact not found",
					e.getMessage());
			assertFalse(e.getMessage().contains("jane"));
		}
		try {
			marketing.deleteSuppression("john smith@example.com");
			fail("Expected PauboxEmailApiException");
		} catch (PauboxEmailApiException e) {
			assertEquals(BASE + "/suppressions/{redacted}", e.getUrl());
			assertFalse(e.getMessage().contains("john"));
		}
	}

	@Test
	public void pathSegmentsEncodeSpacesAsPercent20() throws Exception {
		RecordingTransport transport = new RecordingTransport(200, REF);

		service(transport).getEvent("plan upgraded");

		assertCall(transport, "GET", "/events/plan%20upgraded");
	}

	@Test
	public void nullBodiesAreRejectedLocally() throws Exception {
		RecordingTransport transport = new RecordingTransport(200, REF);
		try {
			service(transport).createContact(null);
			fail("Expected PauboxEmailApiException");
		} catch (PauboxEmailApiException expected) {
			assertTrue(transport.urls.isEmpty());
		}
	}
}

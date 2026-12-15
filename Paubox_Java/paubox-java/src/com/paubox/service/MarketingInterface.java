package com.paubox.service;

import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;
import com.paubox.data.MarketingListRequest;
import com.paubox.data.MarketingListResponse;
import com.paubox.data.MarketingObjectResponse;

public interface MarketingInterface {

	MarketingListResponse listContacts(MarketingListRequest request) throws Exception;

	MarketingObjectResponse createContact(Map<String, Object> contact) throws Exception;

	JsonNode getContact(String contact) throws Exception;

	MarketingObjectResponse updateContact(String contact, Map<String, Object> changes) throws Exception;

	MarketingObjectResponse deleteContact(String contact) throws Exception;

	MarketingObjectResponse restoreContact(String contact) throws Exception;

	MarketingListResponse listContactSegments(String contact, MarketingListRequest request) throws Exception;

	MarketingObjectResponse addContactToSegment(String contact, String segmentId) throws Exception;

	MarketingObjectResponse removeContactFromSegment(String contact, String segmentId) throws Exception;

	MarketingListResponse listContactTopics(String contact, MarketingListRequest request) throws Exception;

	MarketingObjectResponse updateContactTopics(String contact, Map<String, Object> topics) throws Exception;

	MarketingListResponse listContactActivity(String contact, MarketingListRequest request) throws Exception;

	JsonNode getContactEngagement(String contact) throws Exception;

	MarketingListResponse listContactConsentHistory(String contact, MarketingListRequest request) throws Exception;

	MarketingListResponse listContactProperties(MarketingListRequest request) throws Exception;

	MarketingObjectResponse createContactProperty(Map<String, Object> property) throws Exception;

	JsonNode getContactProperty(String id) throws Exception;

	MarketingObjectResponse updateContactProperty(String id, Map<String, Object> changes) throws Exception;

	MarketingObjectResponse deleteContactProperty(String id) throws Exception;

	MarketingListResponse listContactImports(MarketingListRequest request) throws Exception;

	JsonNode createContactImport(Map<String, Object> contactImport) throws Exception;

	JsonNode getContactImport(String id) throws Exception;

	JsonNode previewContactImport(String id) throws Exception;

	JsonNode startContactImport(String id, Map<String, Object> start) throws Exception;

	MarketingListResponse listSegments(MarketingListRequest request) throws Exception;

	MarketingObjectResponse createSegment(Map<String, Object> segment) throws Exception;

	JsonNode previewSegment(Map<String, Object> preview) throws Exception;

	JsonNode getSegmentMetrics(Map<String, Object> params) throws Exception;

	JsonNode getSegment(String id) throws Exception;

	MarketingObjectResponse updateSegment(String id, Map<String, Object> changes) throws Exception;

	MarketingObjectResponse deleteSegment(String id) throws Exception;

	MarketingListResponse listSegmentContacts(String id, MarketingListRequest request) throws Exception;

	MarketingObjectResponse linkFormToSegment(String id, String formId) throws Exception;

	MarketingObjectResponse unlinkFormFromSegment(String id, String formId) throws Exception;

	MarketingListResponse listTopics(MarketingListRequest request) throws Exception;

	MarketingObjectResponse createTopic(Map<String, Object> topic) throws Exception;

	JsonNode getTopic(String id) throws Exception;

	MarketingObjectResponse updateTopic(String id, Map<String, Object> changes) throws Exception;

	MarketingObjectResponse deleteTopic(String id) throws Exception;

	MarketingListResponse listEvents(MarketingListRequest request) throws Exception;

	MarketingObjectResponse createEvent(Map<String, Object> event) throws Exception;

	JsonNode sendEvent(Map<String, Object> event) throws Exception;

	JsonNode getEvent(String event) throws Exception;

	MarketingObjectResponse updateEvent(String event, Map<String, Object> changes) throws Exception;

	MarketingObjectResponse deleteEvent(String event) throws Exception;

	MarketingListResponse listBroadcasts(MarketingListRequest request) throws Exception;

	MarketingObjectResponse createBroadcast(Map<String, Object> broadcast) throws Exception;

	JsonNode getBroadcastMetrics(Map<String, Object> params) throws Exception;

	JsonNode getBroadcast(String id) throws Exception;

	MarketingObjectResponse updateBroadcast(String id, Map<String, Object> changes) throws Exception;

	MarketingObjectResponse deleteBroadcast(String id) throws Exception;

	MarketingObjectResponse duplicateBroadcast(String id) throws Exception;

	JsonNode getBroadcastAudience(String id) throws Exception;

	JsonNode previewBroadcast(String id, Map<String, Object> preview) throws Exception;

	JsonNode testBroadcast(String id, Map<String, Object> test) throws Exception;

	JsonNode sendBroadcast(String id, Map<String, Object> send) throws Exception;

	JsonNode cancelBroadcast(String id) throws Exception;

	MarketingListResponse listBroadcastRecipients(String id, String type, MarketingListRequest request) throws Exception;

	MarketingListResponse listBroadcastClickedLinks(String id, MarketingListRequest request) throws Exception;

	MarketingListResponse listAutomations(MarketingListRequest request) throws Exception;

	MarketingObjectResponse createAutomation(Map<String, Object> automation) throws Exception;

	JsonNode getAutomationMetrics(Map<String, Object> params) throws Exception;

	JsonNode getAutomation(String id) throws Exception;

	MarketingObjectResponse updateAutomation(String id, Map<String, Object> changes) throws Exception;

	MarketingObjectResponse deleteAutomation(String id) throws Exception;

	MarketingObjectResponse duplicateAutomation(String id) throws Exception;

	JsonNode stopAutomation(String id, Map<String, Object> stop) throws Exception;

	MarketingListResponse listAutomationRuns(String id, MarketingListRequest request) throws Exception;

	JsonNode getAutomationRun(String id, String runId) throws Exception;

	MarketingListResponse listExports(MarketingListRequest request) throws Exception;

	JsonNode createExport(Map<String, Object> export) throws Exception;

	JsonNode getExport(String id) throws Exception;

	MarketingListResponse listAuditLog(MarketingListRequest request) throws Exception;

	JsonNode getSettings() throws Exception;

	JsonNode updateSettings(Map<String, Object> changes) throws Exception;

	MarketingListResponse listTemplates(MarketingListRequest request) throws Exception;

	JsonNode createTemplate(Map<String, Object> template) throws Exception;

	JsonNode getTemplate(String template) throws Exception;

	JsonNode updateTemplate(String template, Map<String, Object> changes) throws Exception;

	MarketingObjectResponse deleteTemplate(String template) throws Exception;

	JsonNode publishTemplate(String template) throws Exception;

	JsonNode duplicateTemplate(String template) throws Exception;

	JsonNode renderTemplate(String template, Map<String, Object> render) throws Exception;

	JsonNode revertTemplate(String template, String versionId) throws Exception;

	MarketingListResponse listTemplateVersions(String template, MarketingListRequest request) throws Exception;

	JsonNode getTemplateVersion(String template, String versionId) throws Exception;

	MarketingListResponse listTemplateFolders(MarketingListRequest request) throws Exception;

	JsonNode createTemplateFolder(Map<String, Object> folder) throws Exception;

	JsonNode getTemplateFolder(String id) throws Exception;

	JsonNode updateTemplateFolder(String id, Map<String, Object> changes) throws Exception;

	MarketingObjectResponse deleteTemplateFolder(String id) throws Exception;

	MarketingListResponse listSuppressions(MarketingListRequest request) throws Exception;

	JsonNode createSuppression(Map<String, Object> suppression) throws Exception;

	JsonNode getSuppression(String suppression) throws Exception;

	MarketingObjectResponse deleteSuppression(String suppression) throws Exception;

	JsonNode addSuppressions(List<String> emails) throws Exception;

	JsonNode removeSuppressions(List<String> emails) throws Exception;

	JsonNode removeSuppressionsByIds(List<String> ids) throws Exception;
}

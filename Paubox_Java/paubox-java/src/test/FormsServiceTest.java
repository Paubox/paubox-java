package test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.paubox.data.FormSubmissionRequest;
import com.paubox.service.FormsService;
import com.sun.net.httpserver.HttpServer;

/** Offline: submitForm against a local server, on forms that require hCaptcha and forms that don't. */
public class FormsServiceTest {

    private static final String FORM_ID = "550e8400-e29b-41d4-a716-446655440000";
    private static final String REQUIRED = "{\"message\":\"This form needs an hCaptcha check.\",\"code\":\"captcha_required\"}";

    private final List<String> keys = Collections.synchronizedList(new ArrayList<String>());
    private final List<String> bodies = Collections.synchronizedList(new ArrayList<String>());
    private HttpServer server;
    private int status;
    private String body;
    private String acceptedKey;

    @Before
    public void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/forms/" + FORM_ID + "/submissions", exchange -> {
            String key = exchange.getRequestHeaders().getFirst("Authorization");
            keys.add(key);
            bodies.add(read(exchange.getRequestBody()));
            if (key != null && key.equals(acceptedKey)) {
                exchange.sendResponseHeaders(201, -1);
            } else {
                byte[] bytes = body.getBytes("UTF-8");
                exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(bytes);
                }
            }
            exchange.close();
        });
        server.start();
    }

    @After
    public void stop() {
        server.stop(0);
    }

    private static String read(InputStream in) throws java.io.IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[1024];
        for (int n = in.read(buffer); n > 0; n = in.read(buffer)) {
            out.write(buffer, 0, n);
        }
        return out.toString("UTF-8");
    }

    private void submit(String apiKey, int status, String body) throws Exception {
        this.status = status;
        this.body = body;
        Map<String, Object> data = Collections.<String, Object>singletonMap("name", "Mo\u02bbokai");
        new FormsService(apiKey, "http://127.0.0.1:" + server.getAddress().getPort())
                .submitForm(FORM_ID, new FormSubmissionRequest(data));
    }

    @Test
    public void keepsTheKeyBackFromAnOrdinaryForm() throws Exception {
        submit("key", 201, "");
        assertEquals(Collections.<String>singletonList(null), keys);
        assertTrue(bodies.get(0), bodies.get(0).contains("Mo\u02bbokai"));
    }

    @Test
    public void sendsTheKeyOnceTheFormRequiresCaptcha() throws Exception {
        acceptedKey = "Bearer key";
        submit("key", 422, REQUIRED);
        assertEquals(Arrays.asList(null, "Bearer key"), keys);
        assertEquals(bodies.get(0), bodies.get(1));
    }

    @Test
    public void saysWhatIsNeededWhenTheKeyCannotAccessTheForm() throws Exception {
        assertFails("key", 422, REQUIRED, "requires hCaptcha");
        assertEquals(2, keys.size());
    }

    @Test
    public void doesNotTryAgainWithoutAKey() throws Exception {
        for (String apiKey : new String[] { null, "", " " }) {
            keys.clear();
            assertFails(apiKey, 422, REQUIRED, "requires hCaptcha");
            assertEquals(1, keys.size());
        }
    }

    @Test
    public void doesNotSendTheKeyAfterAnyOtherAnswer() throws Exception {
        acceptedKey = "Bearer key";
        assertFails("key", 422, "{\"message\":\"x\",\"code\":\"captcha_failed\"}", "422");
        assertFails("key", 422, "not json", "422");
        assertFails("key", 422, "", "422");
        assertFails("key", 404, REQUIRED, "Form not found");
        assertEquals(Arrays.asList(null, null, null, null), keys);
    }

    private void assertFails(String apiKey, int status, String body, String message) {
        try {
            submit(apiKey, status, body);
        } catch (Exception e) {
            assertTrue(e.getMessage(), e.getMessage().contains(message));
            return;
        }
        fail("expected submitForm to throw for " + status + " " + body);
    }
}

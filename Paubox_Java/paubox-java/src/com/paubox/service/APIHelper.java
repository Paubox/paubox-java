package com.paubox.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.MalformedURLException;

import org.apache.http.HttpResponse;
import org.apache.http.client.ClientProtocolException;
import org.apache.http.client.methods.HttpDelete;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.client.methods.HttpPatch;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.client.methods.HttpPut;
import org.apache.http.client.params.ClientPNames;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.DefaultHttpClient;
import org.apache.http.impl.conn.PoolingClientConnectionManager;
import org.apache.http.params.CoreConnectionPNames;
import org.apache.http.util.EntityUtils;

public class APIHelper {

	private static final int CONNECT_TIMEOUT_MS = 30000;
	private static final int SOCKET_TIMEOUT_MS = 30000;
	private static final int MAX_CONNECTIONS = 50;
	private static final int MAX_CONNECTIONS_PER_ROUTE = 20;
	private static final DefaultHttpClient HTTP_CLIENT = newClient();

	private static DefaultHttpClient newClient() {
		PoolingClientConnectionManager connections = new PoolingClientConnectionManager();
		connections.setMaxTotal(MAX_CONNECTIONS);
		connections.setDefaultMaxPerRoute(MAX_CONNECTIONS_PER_ROUTE);
		DefaultHttpClient httpClient = new DefaultHttpClient(connections);
		httpClient.getParams().setParameter(CoreConnectionPNames.CONNECTION_TIMEOUT, CONNECT_TIMEOUT_MS);
		httpClient.getParams().setParameter(CoreConnectionPNames.SO_TIMEOUT, SOCKET_TIMEOUT_MS);
		httpClient.getParams().setParameter(ClientPNames.HANDLE_REDIRECTS, Boolean.FALSE);
		return httpClient;
	}
	
	/**
	 * Call http get API
	 * @param baseAPIUrl String
	 * @param authHeader String
	 * @return String
	 * @throws Exception
	 */
	public static String callToAPIByGet(String baseAPIUrl, String authHeader) throws Exception {
		try {
			DefaultHttpClient httpClient = HTTP_CLIENT;
			
			HttpGet getRequest = new HttpGet(baseAPIUrl);			
			getRequest.addHeader("accept", "application/json");
			
			if(null!=authHeader){
				getRequest.addHeader("Authorization", authHeader);
			}				

			HttpResponse response = httpClient.execute(getRequest);
			return processApiResponse(response);					
			
		} catch (ClientProtocolException e) {

			throw new Exception(e);

		} catch (IOException e) {

			throw new Exception(e);
		}
	}

	/**
	 * process the response of API 
	 * @param response
	 * @return
	 * @throws Exception 
	 */
	private static String processApiResponse(HttpResponse response) throws Exception {
				
		BufferedReader rd = new BufferedReader(
				new InputStreamReader(response.getEntity().getContent()));

			StringBuffer result = new StringBuffer();
			String line = "";
			while ((line = rd.readLine()) != null) {
				result.append(line);
			}
		return result.toString();
	}
	
/**
 * Call http POST API
 * @param baseAPIUrl String
 * @param authHeader String
 * @param requestBody String
 * @return String
 * @throws Exception
 */
	public  static String callToAPIByPost(String baseAPIUrl, String authHeader, String requestBody) throws Exception {
		 try {

				DefaultHttpClient httpClient = HTTP_CLIENT;
				HttpPost postRequest = new HttpPost(baseAPIUrl);

				StringEntity input = new StringEntity(requestBody);
				input.setContentType("application/json");
				postRequest.setEntity(input);
				
				if(null!=authHeader){
					postRequest.addHeader("Authorization", authHeader);
				}

				HttpResponse response = httpClient.execute(postRequest);
				
				return processApiResponse(response);

			  } catch (MalformedURLException e) {

				  throw new Exception(e);
			
			  } catch (IOException e) {

				  throw new Exception(e);

			  }

	}

/**
 * Call http POST API and return the HTTP status code.
 * Use when the response body may be empty (e.g. 201 No Content).
 * @param baseAPIUrl String
 * @param authHeader String
 * @param requestBody String
 * @return int HTTP status code
 * @throws Exception
 */
	public static int callToAPIByPostReturnCode(String baseAPIUrl, String authHeader, String requestBody) throws Exception {
		try {
			DefaultHttpClient httpClient = HTTP_CLIENT;
			HttpPost postRequest = new HttpPost(baseAPIUrl);

			StringEntity input = new StringEntity(requestBody);
			input.setContentType("application/json");
			postRequest.setEntity(input);

			if (null != authHeader) {
				postRequest.addHeader("Authorization", authHeader);
			}

			HttpResponse response = httpClient.execute(postRequest);
			EntityUtils.consume(response.getEntity());
			return response.getStatusLine().getStatusCode();

		} catch (MalformedURLException e) {
			throw new Exception(e);
		} catch (IOException e) {
			throw new Exception(e);
		}
	}

/**
 * Call http PUT API
 * @param baseAPIUrl String
 * @param authHeader String
 * @param requestBody String
 * @return String
 * @throws Exception
 */
	public static String callToAPIByPut(String baseAPIUrl, String authHeader, String requestBody) throws Exception {
		try {

			DefaultHttpClient httpClient = HTTP_CLIENT;
			HttpPut putRequest = new HttpPut(baseAPIUrl);

			StringEntity input = new StringEntity(requestBody);
			input.setContentType("application/json");
			putRequest.setEntity(input);

			if (null != authHeader) {
				putRequest.addHeader("Authorization", authHeader);
			}

			HttpResponse response = httpClient.execute(putRequest);

			return processApiResponse(response);

		} catch (MalformedURLException e) {
			throw new Exception(e);
		} catch (IOException e) {
			throw new Exception(e);
		}
	}

	public static String callToAPIByDelete(String baseAPIUrl, String authHeader) throws Exception {
		try {
			DefaultHttpClient httpClient = HTTP_CLIENT;

			HttpDelete deleteRequest = new HttpDelete(baseAPIUrl);
			deleteRequest.addHeader("accept", "application/json");

			if (null != authHeader) {
				deleteRequest.addHeader("Authorization", authHeader);
			}

			HttpResponse response = httpClient.execute(deleteRequest);
			return processApiResponse(response);

		} catch (ClientProtocolException e) {
			throw new Exception(e);
		} catch (IOException e) {
			throw new Exception(e);
		}
	}

	public static String callToAPIByPatch(String baseAPIUrl, String authHeader, String requestBody) throws Exception {
		try {

			DefaultHttpClient httpClient = HTTP_CLIENT;
			HttpPatch patchRequest = new HttpPatch(baseAPIUrl);

			StringEntity input = new StringEntity(requestBody);
			input.setContentType("application/json");
			patchRequest.setEntity(input);

			if (null != authHeader) {
				patchRequest.addHeader("Authorization", authHeader);
			}

			HttpResponse response = httpClient.execute(patchRequest);

			return processApiResponse(response);

		} catch (MalformedURLException e) {
			throw new Exception(e);
		} catch (IOException e) {
			throw new Exception(e);
		}
	}

/**
 * Call http GET API and return the raw response body bytes.
 * Use for binary responses (e.g. CSV or PDF downloads).
 * @param baseAPIUrl String
 * @param authHeader String
 * @return byte[] response body
 * @throws Exception
 */
	public static byte[] callToAPIByGetBytes(String baseAPIUrl, String authHeader) throws Exception {
		try {
			DefaultHttpClient httpClient = HTTP_CLIENT;

			HttpGet getRequest = new HttpGet(baseAPIUrl);
			getRequest.addHeader("accept", "*/*");

			if (null != authHeader) {
				getRequest.addHeader("Authorization", authHeader);
			}

			HttpResponse response = httpClient.execute(getRequest);
			int code = response.getStatusLine().getStatusCode();
			if (code != 200) {
				EntityUtils.consume(response.getEntity());
				throw new Exception("Unexpected response code: " + code);
			}
			return EntityUtils.toByteArray(response.getEntity());

		} catch (ClientProtocolException e) {
			throw new Exception(e);
		} catch (IOException e) {
			throw new Exception(e);
		}
	}

	/**
	 * Call http GET API, keeping the status code.
	 * @param baseAPIUrl String
	 * @param authHeader String
	 * @return ApiResponse
	 * @throws Exception
	 */
	public static ApiResponse callToAPIByGetWithResponse(String baseAPIUrl, String authHeader) throws Exception {
		try {
			HttpGet request = new HttpGet(baseAPIUrl);
			request.addHeader("accept", "application/json");
			if (null != authHeader) {
				request.addHeader("Authorization", authHeader);
			}
			return readResponse(HTTP_CLIENT.execute(request));

		} catch (ClientProtocolException e) {
			throw new Exception(e);
		} catch (IOException e) {
			throw new Exception(e);
		}
	}

	/**
	 * Call http POST API, keeping the status code.
	 * @param baseAPIUrl String
	 * @param authHeader String
	 * @param requestBody String
	 * @return ApiResponse
	 * @throws Exception
	 */
	public static ApiResponse callToAPIByPostWithResponse(String baseAPIUrl, String authHeader, String requestBody)
			throws Exception {
		try {
			HttpPost request = new HttpPost(baseAPIUrl);
			StringEntity input = new StringEntity(requestBody, "UTF-8");
			input.setContentType("application/json");
			request.setEntity(input);
			request.addHeader("accept", "application/json");
			if (null != authHeader) {
				request.addHeader("Authorization", authHeader);
			}
			return readResponse(HTTP_CLIENT.execute(request));

		} catch (ClientProtocolException e) {
			throw new Exception(e);
		} catch (IOException e) {
			throw new Exception(e);
		}
	}

	/**
	 * Call http PATCH API, keeping the status code.
	 * @param baseAPIUrl String
	 * @param authHeader String
	 * @param requestBody String
	 * @return ApiResponse
	 * @throws Exception
	 */
	public static ApiResponse callToAPIByPatchWithResponse(String baseAPIUrl, String authHeader, String requestBody)
			throws Exception {
		try {
			HttpPatch request = new HttpPatch(baseAPIUrl);
			StringEntity input = new StringEntity(requestBody, "UTF-8");
			input.setContentType("application/json");
			request.setEntity(input);
			request.addHeader("accept", "application/json");
			if (null != authHeader) {
				request.addHeader("Authorization", authHeader);
			}
			return readResponse(HTTP_CLIENT.execute(request));

		} catch (ClientProtocolException e) {
			throw new Exception(e);
		} catch (IOException e) {
			throw new Exception(e);
		}
	}

	/**
	 * Call http DELETE API, keeping the status code.
	 * @param baseAPIUrl String
	 * @param authHeader String
	 * @return ApiResponse
	 * @throws Exception
	 */
	public static ApiResponse callToAPIByDeleteWithResponse(String baseAPIUrl, String authHeader) throws Exception {
		try {
			HttpDelete request = new HttpDelete(baseAPIUrl);
			request.addHeader("accept", "application/json");
			if (null != authHeader) {
				request.addHeader("Authorization", authHeader);
			}
			return readResponse(HTTP_CLIENT.execute(request));

		} catch (ClientProtocolException e) {
			throw new Exception(e);
		} catch (IOException e) {
			throw new Exception(e);
		}
	}

	/**
	 * Reads status and body together.
	 *
	 * <p>A 204 carries no entity at all, so {@code getEntity()} is null there
	 * and the body is reported as empty rather than dereferenced.</p>
	 */
	private static ApiResponse readResponse(HttpResponse response) throws IOException {
		int code = response.getStatusLine().getStatusCode();

		if (response.getEntity() == null) {
			return new ApiResponse(code, "");
		}

		BufferedReader rd = new BufferedReader(new InputStreamReader(response.getEntity().getContent(), "UTF-8"));
		try {
			StringBuilder result = new StringBuilder();
			String line;
			while ((line = rd.readLine()) != null) {
				result.append(line);
			}
			return new ApiResponse(code, result.toString());
		} finally {
			rd.close();
		}
	}

}

package com.paubox.common;

public class PauboxEmailApiException extends Exception {

	private static final long serialVersionUID = 1L;

	private final int statusCode;
	private final String name;
	private final String url;
	private final String responseBody;

	public PauboxEmailApiException(String message) {
		this(message, 0, null, null, null);
	}

	public PauboxEmailApiException(String message, int statusCode, String name, String url, String responseBody) {
		super(message);
		this.statusCode = statusCode;
		this.name = name;
		this.url = url;
		this.responseBody = responseBody;
	}

	public int getStatusCode() {
		return statusCode;
	}

	public String getName() {
		return name;
	}

	public String getUrl() {
		return url;
	}

	public String getResponseBody() {
		return responseBody;
	}
}

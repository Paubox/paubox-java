package com.paubox.data;

public class MarketingObjectResponse {

	private String object;
	private String id;
	private boolean deleted;

	public String getObject() { return object; }
	public void setObject(String object) { this.object = object; }

	public String getId() { return id; }
	public void setId(String id) { this.id = id; }

	public boolean isDeleted() { return deleted; }
	public void setDeleted(boolean deleted) { this.deleted = deleted; }
}

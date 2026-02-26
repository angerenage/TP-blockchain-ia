package org.univ_paris8.iut.montreuil.arollet;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;

public class Block {
	private final int index;
	private final Instant timestamp;
	private final String eventId;
	private final String artist;
	private final Status status;
	private final String ticketOwner;
	private final String data;
	private final String previousHash;
	private long nonce;
	private String validator;
	private String hash;

	public Block(int index, String eventId, String artist, Status status, String ticketOwner, String data, String previousHash) {
		this.index = index;
		this.timestamp = Instant.now();
		this.eventId = eventId;
		this.artist = artist;
		this.status = status;
		this.ticketOwner = ticketOwner;
		this.data = data;
		this.previousHash = previousHash;
		this.nonce = 0L;
		this.validator = "";
		this.hash = calculateHash();
	}

	public int getIndex() {
		return index;
	}

	public Instant getTimestamp() {
		return timestamp;
	}

	public String getEventId() {
		return eventId;
	}

	public String getArtist() {
		return artist;
	}

	public Status getStatus() {
		return status;
	}

	public String getTicketOwner() {
		return ticketOwner;
	}

	public String getData() {
		return data;
	}

	public String getPreviousHash() {
		return previousHash;
	}

	public long getNonce() {
		return nonce;
	}

	void setNonce(long nonce) {
		this.nonce = nonce;
	}

	public String getValidator() {
		return validator;
	}

	void setValidator(String validator) {
		this.validator = validator == null ? "" : validator;
	}

	public String getHash() {
		return hash;
	}

	void setHash(String hash) {
		this.hash = hash;
	}

	public String calculateHash() {
		try {
			String input = index + timestamp.toEpochMilli() + eventId + artist + status.name() + ticketOwner + data + previousHash + nonce + validator;
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			byte[] hashBytes = digest.digest(input.getBytes(StandardCharsets.UTF_8));
			StringBuilder hexString = new StringBuilder();
			for (byte b : hashBytes) hexString.append(String.format("%02x", b));
			return hexString.toString();
		} catch (Exception e) {
			throw new RuntimeException(e);
		}
	}
}

package org.univ_paris8.iut.montreuil.arollet;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public class BlocksServlet extends HttpServlet {
	private final Blockchain blockchain;
	private final ObjectMapper objectMapper;

	public BlocksServlet(Blockchain blockchain, ObjectMapper objectMapper) {
		this.blockchain = blockchain;
		this.objectMapper = objectMapper;
	}

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
		try {
			AddBlockRequest request = objectMapper.readValue(req.getInputStream(), AddBlockRequest.class);
			validateRequest(request);
			blockchain.addBlock(
				request.eventId,
				request.artist,
				request.status,
				request.ticketOwner,
				request.data
			);
			writeJson(resp, HttpServletResponse.SC_CREATED, Map.of("message", "Block added", "valid", blockchain.isChainValid()));
		} catch (IllegalArgumentException e) {
			writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, Map.of("error", e.getMessage()));
		} catch (Exception e) {
			writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, Map.of("error", "Invalid JSON payload"));
		}
	}

	private void validateRequest(AddBlockRequest request) {
		if (request == null) {
			throw new IllegalArgumentException("Request body is required");
		}
		if (isBlank(request.eventId)) {
			throw new IllegalArgumentException("eventId is required");
		}
		if (isBlank(request.artist)) {
			throw new IllegalArgumentException("artist is required");
		}
		if (request.status == null) {
			throw new IllegalArgumentException("status is required");
		}
		if (isBlank(request.ticketOwner)) {
			throw new IllegalArgumentException("ticketOwner is required");
		}
		if (isBlank(request.data)) {
			throw new IllegalArgumentException("data is required");
		}
	}

	private boolean isBlank(String value) {
		return value == null || value.isBlank();
	}

	private void writeJson(HttpServletResponse resp, int statusCode, Object body) throws IOException {
		resp.setStatus(statusCode);
		resp.setContentType("application/json");
		resp.setCharacterEncoding(StandardCharsets.UTF_8.name());
		objectMapper.writeValue(resp.getOutputStream(), body);
	}

	static class AddBlockRequest {
		public String eventId;
		public String artist;
		public Status status;
		public String ticketOwner;
		public String data;
	}
}

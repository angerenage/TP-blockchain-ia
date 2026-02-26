package org.univ_paris8.iut.montreuil.arollet;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

public class ChainServlet extends HttpServlet {
	private final Blockchain blockchain;
	private final ObjectMapper objectMapper;

	public ChainServlet(Blockchain blockchain, ObjectMapper objectMapper) {
		this.blockchain = blockchain;
		this.objectMapper = objectMapper;
	}

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
		writeJson(resp, HttpServletResponse.SC_OK, blockchain.getChainSnapshot());
	}

	private void writeJson(HttpServletResponse resp, int statusCode, Object body) throws IOException {
		resp.setStatus(statusCode);
		resp.setContentType("application/json");
		resp.setCharacterEncoding(StandardCharsets.UTF_8.name());
		objectMapper.writeValue(resp.getOutputStream(), body);
	}
}

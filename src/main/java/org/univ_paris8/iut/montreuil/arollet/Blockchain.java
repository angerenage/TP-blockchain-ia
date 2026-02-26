package org.univ_paris8.iut.montreuil.arollet;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class Blockchain {
	private final List<Block> chain;
	private final ConsensusMechanism consensusMechanism;

	public Blockchain() {
		this(ConsensusFactory.create(BlockchainConfig.load()));
	}

	public Blockchain(ConsensusMechanism consensusMechanism) {
		this.consensusMechanism = consensusMechanism;
		chain = new ArrayList<>();
		Block genesisBlock = new Block(
			0,
			"EVT-000",
			"SYSTEM",
			Status.CREATED,
			"SYSTEM",
			"Depart chaine logistique",
			"0"
		);
		consensusMechanism.sealBlock(genesisBlock);
		chain.add(genesisBlock);
	}

	public synchronized void addBlock(String eventId, String artist, Status status, String ticketOwner, String data) {
		Block lastBlock = chain.get(chain.size() - 1);
		Block newBlock = new Block(
			chain.size(),
			eventId,
			artist,
			status,
			ticketOwner,
			data,
			lastBlock.getHash()
		);
		consensusMechanism.sealBlock(newBlock);
		chain.add(newBlock);
	}

	public synchronized List<Block> getChainSnapshot() {
		return List.copyOf(chain);
	}

	public synchronized boolean isChainValid() {
		if (chain.isEmpty()) {
			return false;
		}
		if (!consensusMechanism.validateBlock(chain.get(0), null)) {
			return false;
		}
		for (int i = 1; i < chain.size(); i++) {
			Block current = chain.get(i);
			Block previous = chain.get(i - 1);
			if (!current.getPreviousHash().equals(previous.getHash())) return false;
			if (!consensusMechanism.validateBlock(current, previous)) return false;
		}
		return true;
	}

	public String getConsensusName() {
		return consensusMechanism.getName();
	}

	public void displayChain() {
		for (Block block : chain) {
			System.out.println("Index        : " + block.getIndex());
			System.out.println("Horodatage   : " + block.getTimestamp());
			System.out.println("Event ID     : " + block.getEventId());
			System.out.println("Artist       : " + block.getArtist());
			System.out.println("Status       : " + block.getStatus());
			System.out.println("Ticket owner : " + block.getTicketOwner());
			System.out.println("Donnees      : " + block.getData());
			System.out.println("Hash prec.   : " + block.getPreviousHash());
			System.out.println("Nonce        : " + block.getNonce());
			System.out.println("Validateur   : " + block.getValidator());
			System.out.println("Hash         : " + block.getHash());
			System.out.println("-------------------------------------");
		}
	}

	public void exportAsJson(String filename) {
		try {
			ObjectMapper objectMapper = new ObjectMapper();
			objectMapper.registerModule(new JavaTimeModule());
			objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
			objectMapper.writerWithDefaultPrettyPrinter().writeValue(new File(filename), chain);
		} catch (Exception e) {
			throw new RuntimeException("Unable to export blockchain as JSON", e);
		}
	}
}

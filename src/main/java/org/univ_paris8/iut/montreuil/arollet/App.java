package org.univ_paris8.iut.montreuil.arollet;

public class App {
	public static void main(String[] args) throws Exception {
		BlockchainConfig config = BlockchainConfig.load();
		Blockchain blockchain = new Blockchain(ConsensusFactory.create(config));


		String eventId = "EVT-2026-001";
		String artist = "Daft Punk";

		blockchain.addBlock(
			eventId,
			artist,
			Status.ISSUED,
			"Alice",
			"Ticket bought by Alice"
		);
		blockchain.addBlock(
			eventId,
			artist,
			Status.TRANSFERRED,
			"Bob",
			"Ticket resold from Alice to Bob"
		);
		blockchain.addBlock(
			eventId,
			artist,
			Status.TRANSFERRED,
			"Charlie",
			"Ticket resold from Bob to Charlie"
		);
		blockchain.addBlock(
			eventId,
			artist,
			Status.USED,
			"Charlie",
			"Ticket scanned at venue entrance"
		);


		BlockchainApiServer apiServer = new BlockchainApiServer(blockchain, 8080);
		apiServer.start();

		System.out.println("API started on http://localhost:8080");
		System.out.println("Consensus: " + blockchain.getConsensusName());
		System.out.println("GET  /chain");
		System.out.println("POST /blocks");
		apiServer.join();
	}
}

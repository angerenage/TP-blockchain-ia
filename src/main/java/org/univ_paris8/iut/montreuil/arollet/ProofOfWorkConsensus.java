package org.univ_paris8.iut.montreuil.arollet;

public class ProofOfWorkConsensus implements ConsensusMechanism {
	private final int difficulty;
	private final String requiredPrefix;

	public ProofOfWorkConsensus(int difficulty) {
		if (difficulty < 0 || difficulty > 64) {
			throw new IllegalArgumentException("pow.difficulty must be between 0 and 64");
		}
		this.difficulty = difficulty;
		this.requiredPrefix = "0".repeat(difficulty);
	}

	@Override
	public void sealBlock(Block block) {
		block.setValidator("");
		block.setNonce(0L);
		block.setHash(block.calculateHash());
		while (!block.getHash().startsWith(requiredPrefix)) {
			block.setNonce(block.getNonce() + 1L);
			block.setHash(block.calculateHash());
		}
	}

	@Override
	public boolean validateBlock(Block block, Block previousBlock) {
		if (block == null) {
			return false;
		}
		if (!block.getHash().equals(block.calculateHash())) {
			return false;
		}
		return block.getHash().startsWith(requiredPrefix);
	}

	@Override
	public String getName() {
		return ConsensusType.POW.name();
	}

	public int getDifficulty() {
		return difficulty;
	}
}

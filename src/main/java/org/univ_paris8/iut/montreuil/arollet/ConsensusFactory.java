package org.univ_paris8.iut.montreuil.arollet;

public final class ConsensusFactory {
	private ConsensusFactory() {}

	public static ConsensusMechanism create(BlockchainConfig config) {
		if (config.getConsensusType() == ConsensusType.POS) {
			return new ProofOfStakeConsensus(config.getPosValidatorStakes());
		}
		return new ProofOfWorkConsensus(config.getPowDifficulty());
	}
}

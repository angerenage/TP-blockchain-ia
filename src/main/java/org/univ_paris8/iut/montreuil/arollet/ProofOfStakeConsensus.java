package org.univ_paris8.iut.montreuil.arollet;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.Map;

public class ProofOfStakeConsensus implements ConsensusMechanism {
	private final LinkedHashMap<String, Integer> validatorStakes;
	private final int totalStake;

	public ProofOfStakeConsensus(Map<String, Integer> validatorStakes) {
		if (validatorStakes == null || validatorStakes.isEmpty()) {
			throw new IllegalArgumentException("pos.validators must define at least one validator");
		}
		this.validatorStakes = new LinkedHashMap<>();
		int stakeAccumulator = 0;
		for (Map.Entry<String, Integer> entry : validatorStakes.entrySet()) {
			String validator = entry.getKey() == null ? "" : entry.getKey().trim();
			Integer stake = entry.getValue();
			if (validator.isEmpty()) {
				throw new IllegalArgumentException("Validator name cannot be blank");
			}
			if (stake == null || stake <= 0) {
				throw new IllegalArgumentException("Validator stake must be > 0 for " + validator);
			}
			this.validatorStakes.put(validator, stake);
			stakeAccumulator += stake;
		}
		this.totalStake = stakeAccumulator;
	}

	@Override
	public void sealBlock(Block block) {
		String selectedValidator = selectValidator(block.getPreviousHash(), block.getIndex());
		block.setValidator(selectedValidator);
		block.setNonce(0L);
		block.setHash(block.calculateHash());
	}

	@Override
	public boolean validateBlock(Block block, Block previousBlock) {
		if (block == null) {
			return false;
		}
		if (!block.getHash().equals(block.calculateHash())) {
			return false;
		}
		if (block.getNonce() != 0L) {
			return false;
		}
		String expectedValidator = selectValidator(block.getPreviousHash(), block.getIndex());
		return expectedValidator.equals(block.getValidator());
	}

	@Override
	public String getName() {
		return ConsensusType.POS.name();
	}

	private String selectValidator(String previousHash, int index) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			String input = previousHash + ":" + index;
			byte[] randomBytes = digest.digest(input.getBytes(StandardCharsets.UTF_8));
			BigInteger randomValue = new BigInteger(1, randomBytes);
			int winningStakeIndex = randomValue.mod(BigInteger.valueOf(totalStake)).intValue();

			int cumulativeStake = 0;
			String lastValidator = null;
			for (Map.Entry<String, Integer> entry : validatorStakes.entrySet()) {
				lastValidator = entry.getKey();
				cumulativeStake += entry.getValue();
				if (winningStakeIndex < cumulativeStake) {
					return entry.getKey();
				}
			}
			return lastValidator;
		} catch (Exception e) {
			throw new RuntimeException("Unable to select validator", e);
		}
	}
}

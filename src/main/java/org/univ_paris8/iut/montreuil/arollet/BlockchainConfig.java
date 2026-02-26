package org.univ_paris8.iut.montreuil.arollet;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

public class BlockchainConfig {
	private static final String CONFIG_PATH_PROPERTY = "blockchain.config.path";
	private static final String DEFAULT_RESOURCE_FILE = "/blockchain.properties";

	private final ConsensusType consensusType;
	private final int powDifficulty;
	private final LinkedHashMap<String, Integer> posValidatorStakes;

	public BlockchainConfig(ConsensusType consensusType, int powDifficulty, Map<String, Integer> posValidatorStakes) {
		this.consensusType = consensusType;
		this.powDifficulty = powDifficulty;
		this.posValidatorStakes = new LinkedHashMap<>(posValidatorStakes);
	}

	public ConsensusType getConsensusType() {
		return consensusType;
	}

	public int getPowDifficulty() {
		return powDifficulty;
	}

	public LinkedHashMap<String, Integer> getPosValidatorStakes() {
		return new LinkedHashMap<>(posValidatorStakes);
	}

	public static BlockchainConfig load() {
		Properties properties = new Properties();
		String externalConfigPath = System.getProperty(CONFIG_PATH_PROPERTY);

		try {
			if (externalConfigPath != null && !externalConfigPath.isBlank()) {
				try (InputStream in = Files.newInputStream(Path.of(externalConfigPath))) {
					properties.load(in);
				}
			} else {
				try (InputStream in = BlockchainConfig.class.getResourceAsStream(DEFAULT_RESOURCE_FILE)) {
					if (in != null) {
						properties.load(in);
					}
				}
			}
		} catch (Exception e) {
			throw new RuntimeException("Unable to load blockchain configuration", e);
		}

		return fromProperties(properties);
	}

	public static BlockchainConfig fromProperties(Properties properties) {
		String modeRaw = properties.getProperty("consensus.mode", "POW").trim().toUpperCase();
		ConsensusType mode;
		try {
			mode = ConsensusType.valueOf(modeRaw);
		} catch (IllegalArgumentException e) {
			throw new IllegalArgumentException("Unsupported consensus.mode: " + modeRaw);
		}

		String difficultyRaw = properties.getProperty("pow.difficulty", "4").trim();
		int powDifficulty;
		try {
			powDifficulty = Integer.parseInt(difficultyRaw);
		} catch (NumberFormatException e) {
			throw new IllegalArgumentException("pow.difficulty must be an integer");
		}

		LinkedHashMap<String, Integer> stakes = parseValidatorStakes(properties.getProperty("pos.validators", "SYSTEM:100"));
		return new BlockchainConfig(mode, powDifficulty, stakes);
	}

	private static LinkedHashMap<String, Integer> parseValidatorStakes(String rawStakes) {
		LinkedHashMap<String, Integer> stakes = new LinkedHashMap<>();
		if (rawStakes == null || rawStakes.isBlank()) {
			return stakes;
		}

		String[] pairs = rawStakes.split(",");
		for (String pair : pairs) {
			String[] parts = pair.split(":");
			if (parts.length != 2) {
				throw new IllegalArgumentException("Invalid validator definition: " + pair);
			}

			String validator = parts[0].trim();
			String stakeRaw = parts[1].trim();
			if (validator.isEmpty()) {
				throw new IllegalArgumentException("Validator name cannot be blank");
			}

			try {
				int stake = Integer.parseInt(stakeRaw);
				if (stake <= 0) {
					throw new IllegalArgumentException("Stake must be > 0 for validator: " + validator);
				}
				stakes.put(validator, stake);
			} catch (NumberFormatException e) {
				throw new IllegalArgumentException("Stake must be an integer for validator: " + validator);
			}
		}
		return stakes;
	}
}

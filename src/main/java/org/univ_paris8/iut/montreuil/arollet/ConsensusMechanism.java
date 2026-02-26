package org.univ_paris8.iut.montreuil.arollet;

public interface ConsensusMechanism {
	void sealBlock(Block block);
	boolean validateBlock(Block block, Block previousBlock);
	String getName();
}

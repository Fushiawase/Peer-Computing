package fr.uge.Enums;

public enum TransfertType {
	BROADCAST,
	TRANSFERT,
	LOCAL,
	TO_ROOT;

	public byte getTransfert() {
		return (byte) ordinal();
	}
}

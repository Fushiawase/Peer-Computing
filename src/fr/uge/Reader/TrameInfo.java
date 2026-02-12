package fr.uge.Reader;

import fr.uge.Enums.Opcode;
import fr.uge.Enums.TransfertType;

public record TrameInfo(TransfertType transfertType, Opcode opcode) {
	
}
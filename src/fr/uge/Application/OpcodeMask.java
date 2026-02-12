package fr.uge.Application;

import java.util.Arrays;
import java.util.BitSet;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.IntStream;

import fr.uge.Enums.Opcode;

public class OpcodeMask {
	private final BitSet bitset = new BitSet(Opcode.values().length);
	private ReentrantLock lock = new ReentrantLock();
	
	public void setAccept(Opcode... op) {
		lock.lock();
		try {
			Arrays.stream(op).mapToInt(Opcode::ordinal).forEach(bitset::set);
		} finally {
			lock.unlock();
		}
	}
	
	public void setIgnore(Opcode... op) {
		lock.lock();
		try {
			Arrays.stream(op).mapToInt(Opcode::ordinal).forEach(bitset::clear);
		} finally {
			lock.unlock();
		}
	}
	
	public boolean isAccepted(Opcode op) {
		lock.lock();
		try {
			return bitset.get(op.ordinal());
		} finally {
			lock.unlock();
		}
	}
	
	public void setAllAccept() {
		lock.lock();
		try {
			IntStream.range(0, Opcode.values().length).forEach(bitset::set);
		} finally {
			lock.unlock();
		}
	}
	
	public void setAllIgnore() {
		lock.lock();
		try {
			IntStream.range(0, Opcode.values().length).forEach(bitset::clear);
		} finally {
			lock.unlock();
		}
	}
}

package fr.uge.Application;

import java.io.*;
import java.net.InetSocketAddress;
import java.util.*;

import fr.uge.Payload.Payload;
import fr.uge.Payload.Payload.Range;
import fr.uge.Trame.TrameTransfert;

public class ValuesUnit {
	private ArrayDeque<Range> unsentValues = new ArrayDeque<>();
	private final TreeSet<Long> retrievedValues = new TreeSet<Long>();
	private Writer writer;
	private long nbOfRetrievedValues;
	private long totalValues;
	public boolean isProcessingRequest;
	private long currentRequestId;
	private Range initialRange;
	private Payload.CheckerInfo checkerInfo;
	private final Application application;


	private double lastProgress;

	public ValuesUnit(Application application){
		this.application = application;
	}

	public void NewRequest(Range values, String outFile, Payload.CheckerInfo checkerInfo){
		if(isProcessingRequest){
			System.out.println("Last request isn't done, retry again later");
			return;
		}
		try {
			writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(outFile), "utf-8"));
		} catch (UnsupportedEncodingException | FileNotFoundException e) {
			throw new RuntimeException(e);
		}
		unsentValues.clear();
		retrievedValues.clear();
		lastProgress = 0d;
		initialRange = values;
		this.checkerInfo = checkerInfo;
		queueValues(values);
		totalValues = values.sup() - values.inf();
		nbOfRetrievedValues = 0L;
		isProcessingRequest = true;

		application.routingTable.connectedAddresses().forEach(a -> {
			SendWorkRequest(a, checkerInfo);
		});
		var request = new ComputeUnit.Request(currentRequestId, application.localAddress, checkerInfo);
		if(application.computeUnit.handlerAvailableForRequest(request)){
			long maxValues = totalValues / (application.routingTable.connectedAddresses().size() + 1);
			var ranges = takeValues(Math.min(maxValues, ComputeUnit.VALUES_PER_THREAD));
			application.computeUnit.createRequest(request);
			application.computeUnit.launchRequestWithValues(request, ranges);
		}
	}

	public void applicationNowAvailable(InetSocketAddress a){
		if(!isProcessingRequest)
			return;
		//System.out.println("An application just signaled being available : " + a.toString());

		SendWorkRequest(a, checkerInfo);
	}

	private void SendWorkRequest(InetSocketAddress dst, Payload.CheckerInfo checkerInfo){
		long maxValues = totalValues / (application.routingTable.connectedAddresses().size() + 1);
		var workRequest = new TrameTransfert();
		workRequest.assignIdSrc(application.localAddress);
		workRequest.assignIdDst(dst);
		workRequest.assignPayload(new Payload.work_Request(currentRequestId, checkerInfo, initialRange,  maxValues + 1));
		application.transfert(workRequest);
	}
	
	private void queueValues(Range values) {
		unsentValues.push(values);
	}

	private void queueValues(List<Range> ranges){
		ranges.forEach(this::queueValues);
	}

	public List<Range> takeValues(long length){
		var lengthLeft = length;
		var ranges = new ArrayList<Range>();
		while(!unsentValues.isEmpty() && lengthLeft > 0){
			var range = unsentValues.pop();
			var rangeLength = range.sup() - range.inf();
			if(rangeLength > lengthLeft) {
				ranges.add(new Range(range.inf(), range.inf() + lengthLeft));
				queueValues(new Range(range.inf() + lengthLeft, range.sup()));
			}
			else
				ranges.add(range);

			lengthLeft -= Math.min(lengthLeft, rangeLength);
		}
		if(unsentValues.isEmpty())
			retryUnreceivedValues();
		return ranges;
	}

	public void addResult(long value, String result, long requestId){
		if(requestId != this.currentRequestId)
			return;

		if(retrievedValues.contains(value))
			return;
		retrievedValues.add(value);
		nbOfRetrievedValues++;
		try{
			writer.write(result + "\n");
		} catch (IOException e) {
			throw new RuntimeException(e);
		}

		var progress = Progress();
		//System.out.println(progress);
		if(progress == 1d){
			isProcessingRequest = false;
			currentRequestId++;
		}

		if(unsentValues.isEmpty())
			retryUnreceivedValues();
	}

	private double Progress(){
		var currentProgress =  (double) nbOfRetrievedValues / totalValues;

		if(currentProgress > 0.25d && lastProgress < 0.25d)
			System.out.println("25% achieved");

		if(currentProgress > 0.50d && lastProgress < 0.50d)
			System.out.println("50% achieved");

		if(currentProgress > 0.75d && lastProgress < 0.75d)
			System.out.println("75% achieved");

		if(currentProgress == 1d)
			System.out.println("100% achieved");

		return lastProgress = currentProgress;
	}

	private void retryUnreceivedValues(){
		var currentIndex = initialRange.inf();
		var ranges = new ArrayList<Range>();
		while(currentIndex < initialRange.sup()){
			while(currentIndex < initialRange.sup() && retrievedValues.contains(currentIndex)) currentIndex++;
			if(currentIndex >= initialRange.sup())
				break;
			var range = getUntreatedRange(currentIndex);
			ranges.add(range);
			currentIndex += range.sup() - range.inf();
		}
		queueValues(ranges);
	}

	private Range getUntreatedRange(long currentIndex){
		var start = currentIndex;
		while(currentIndex < initialRange.sup() && !retrievedValues.contains(currentIndex)) currentIndex++;
		return new Range(start, currentIndex);
	}
}

package fr.uge.Application;

import java.net.InetSocketAddress;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.IntStream;
import java.util.stream.LongStream;

import fr.uge.Payload.Payload;
import fr.uge.Payload.Payload.Range;
import fr.uge.Trame.TrameBroadcast;
import fr.uge.Trame.TrameTransfert;
import fr.uge.ugegreed.Checker;
import uge.clienttest.Client;

public class ComputeUnit {
	public record Request(long id, InetSocketAddress src, Payload.CheckerInfo checkerInfo, Checker checker){
		public Request(long id, InetSocketAddress src, Payload.CheckerInfo checkerInfo){
			this(id, src, checkerInfo, null);
		}

		public Request(long id, InetSocketAddress src, Checker checker){
			this(id, src, null, checker);
		}

		public Request(long id, InetSocketAddress src){
			this(id, src, null, null);
		}

		@Override
		public boolean equals(Object obj) {
			if(obj instanceof Request req)
				return id == req.id && src.equals(req.src);
			return false;
		}
	}
	
	public class RequestHandlerThread{
		private volatile Request request;

		private ArrayDeque<Range> ranges = new ArrayDeque<>();

		private final ReentrantLock lock = new ReentrantLock();
		private final Condition availableCondition = lock.newCondition();
		public volatile boolean available = true;

		public RequestHandlerThread(Application application, ComputeUnit unit) {
			Objects.requireNonNull(application);
			
			Thread.ofPlatform().start(() -> {
				for(;;){
					if(ranges.isEmpty() && request != null){
						if(application.localAddress.equals(request.src)){
							application.valuesUnit.applicationNowAvailable(application.localAddress);
						}
						else{
							var trame = new TrameBroadcast();
							trame.assignIdSrc(application.localAddress);
							trame.assignPayload(new Payload.Thread_Available(application.localAddress));
							application.broadcast(trame);
						}
						unit.pendingRequests.remove(request);
						request = null;
					}
					Range range;
					lock.lock();
					try{
						while(ranges.isEmpty()){
							available = true;
							//System.out.println("waiting for new values");
							availableCondition.await();
						}
						//System.out.println("stopped waiting");
						range = ranges.pop();
					} catch (InterruptedException e) {
						throw new RuntimeException(e);
					} finally {
						lock.unlock();
					}
					LongStream.range(range.inf(), range.sup()).forEach(value -> {
						String result = null;
						Payload.Work_Response_Result payload = null;
						try {
							result = request.checker.check(value);
							payload = new Payload.Work_Response_Result(request.id, new Payload.Response(value, (byte) 0, result));
						} catch (InterruptedException e) {
							System.out.println("Interrupted");
							payload = new Payload.Work_Response_Result(request.id, new Payload.Response(value, (byte) 1));
						}
						if(request.src == application.localAddress){
							application.valuesUnit.addResult(value, result, request.id);
						}
						else{
							var trame = new TrameTransfert();
							trame.assignIdSrc(application.localAddress);
							trame.assignIdDst(request.src);
							trame.assignPayload(payload);
							application.transfert(trame);
						}
					});
				}
			});
		}

		public void NewRequest(Request newRequest, List<Range> ranges){
			lock.lock();
			try{
				request = newRequest;
				this.ranges.addAll(ranges);
				available = false;
				//System.out.println("received new values");
				availableCondition.signal();
			} finally {
				lock.unlock();
			}
		}
	}
	
	public final static long VALUES_PER_THREAD = 50;
	private final static int NB_OF_THREADS = 5;
	
	private final Application application;

	private final ArrayList<Request> pendingRequests = new ArrayList<>();
	public final ArrayList<RequestHandlerThread> handlers = new ArrayList<RequestHandlerThread>();
	
	public ComputeUnit(Application application) {
		Objects.requireNonNull(application);
		this.application = application;

		IntStream.range(0, NB_OF_THREADS).forEach(i -> {
			handlers.add(new RequestHandlerThread(application, this));
		});
	}

	public void createRequest(Request request){
		var checkerInfo = request.checkerInfo;
		var checker = Client.checkerFromHTTP(checkerInfo.url(), checkerInfo.className());
		if(!checker.isPresent()){
			System.out.println("checker couldn't be retrieved");
			var trame = new TrameTransfert();
			trame.assignIdSrc(application.localAddress);
			trame.assignIdDst(request.src);
			trame.assignPayload(new Payload.Work_Response_Result(request.id, new Payload.Response(0L, (byte) 3)));
			return;
		}
		pendingRequests.add(new Request(request.id, request.src, checker.get()));
	}
	
	public void launchRequestWithValues(Request request, List<Range> ranges) {
		Objects.requireNonNull(request);
		Objects.requireNonNull(ranges);
		//System.out.println(ranges);

		var availableHandler = handlers.stream().filter(h -> h.available).findFirst();
		if(availableHandler.isEmpty())
			return;

		availableHandler.get().NewRequest(pendingRequests.stream().filter(pending -> pending.equals(request)).findFirst().get(), ranges);
	}
	
	public boolean handlerAvailableForRequest(Request request) {
		return handlers.stream().anyMatch(h -> h.available);
	}
}

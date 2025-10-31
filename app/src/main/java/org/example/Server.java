package org.example;

import java.net.*;
import java.util.ArrayList;
import java.util.concurrent.*;
import java.io.*;

public class Server {

  // Initialize socket and input stream
  private ServerSocket serverSocket = null;
  private ExecutorService executorService = null;
  private Dispatcher dispatcher = null;

  // Constructor with port
  public Server(int port) {

    // Starts server and waits for a connection
    try {
      serverSocket = new ServerSocket(port);
      executorService = Executors.newVirtualThreadPerTaskExecutor();
      dispatcher = new Dispatcher();
      new Thread(dispatcher).start();
      serverSocket.setSoTimeout(30 * 1000); // 30 second timeout if no new client joined

      System.out.println("Server started");

      try {
        while (true) {
          System.out.println("Waiting for a client ...");
          Socket socket = serverSocket.accept();
          System.out.println("Client accepted");
          executorService.execute(new ClientHandler(socket, dispatcher));
        }
      } catch (SocketTimeoutException ste) {
        System.out.println("30 seconds past since last client joined.\nStopped accepting new clients!");
      }
      dispatcher.notifyAcceptorHasStopped();
      serverSocket.close();

    } catch (IOException i) {
      System.out.println(i);
    }
  }
}

class Dispatcher implements Runnable {
  private volatile boolean stopped = false;
  private volatile boolean acceptorStopped = false;
  private final LinkedBlockingQueue<String> messageQueue;
  private final CopyOnWriteArrayList<ClientHandler> clientHandlers;

  public Dispatcher() {
    messageQueue = new LinkedBlockingQueue<String>();
    clientHandlers = new CopyOnWriteArrayList<ClientHandler>();
  }

  public void run() {
    ArrayList<String> toSendMessages = new ArrayList<String>();
    while (!stopped) {
      toSendMessages.clear();
      int messageCount = messageQueue.drainTo(toSendMessages);

      if (messageCount > 0) {
        for (String message : toSendMessages)
          for (ClientHandler client : clientHandlers)
            client.sendMessage(message);
        continue;
      }
      try {
        Thread.sleep(500);
      } catch (InterruptedException i) {
        System.out.println(i);
      }
    }
    System.out.println("Dispatched Thread stopped!");
  }

  public void registerClientHandler(ClientHandler clientHandler) {
    if (stopped) {
      System.out.println("Couldn't register Client Handler, since Dispatcher is not running!");
      return;
    }
    clientHandlers.add(clientHandler);
  }

  public void unregisterClientHandler(ClientHandler clientHandler) {
    clientHandlers.remove(clientHandler);
    if (clientHandlers.size() == 0 && this.acceptorStopped) this.stop();
  }

  public void notifyAcceptorHasStopped() {
    this.acceptorStopped = true;
    if (clientHandlers.size() == 0) this.stop();
  }

  public void sendMessage(String name, String message) {
    try {
      messageQueue.put("[" + name + "] " + message);
    }
    catch (InterruptedException ie) {
      System.out.println(ie);
    }
  }

  private void stop() {
    this.stopped = true;
  }
}

class ClientHandler implements Runnable {
  private final Socket socket;
  private final DataInputStream in;
  private final DataOutputStream out;
  private final Dispatcher dispatcher;
  private String name;

  public ClientHandler(Socket socket, Dispatcher dispatcher) throws IOException {
    this.socket = socket;
    this.dispatcher = dispatcher;
    this.in = new DataInputStream(socket.getInputStream());
    this.out = new DataOutputStream(socket.getOutputStream());

    this.dispatcher.registerClientHandler(this);
  }

  public void run() {
    outer: while (true) {
      try {
        String data = in.readUTF();
        String xData = data.length() > 2 ? data.substring(2) : "";
        switch (data.charAt(0)) {
          case SendType.NAME:
            this.name = xData;
            break;
          case SendType.MESSAGE:
            dispatcher.sendMessage(this.name, xData);
            break;
          case SendType.QUIT:
            System.out.println(name + " has quit!");
            break outer;
          case SendType.COMMAND:
          default:
            System.out.println("Unknown send type");
        }
      }
      catch (IOException ioe) {
        System.out.println(ioe);
      }
    }
    disconnect();
  }

  // Called only from Dispatcher Thread
  public void sendMessage(String message) {
    try {
      out.writeUTF(message);
    } catch (IOException i) {
      System.out.println(i);
    }
  }

  private void disconnect() {
    dispatcher.unregisterClientHandler(this);
    try {
      in.close();
      out.close();
      socket.close();
    } catch (IOException i) {
      System.out.println(i);
    }
  }
}
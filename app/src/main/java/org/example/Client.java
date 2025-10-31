package org.example;

import java.util.Scanner;
import java.io.*;
import java.net.*;

final class SendType {
  public static final char NAME = 'n';
  public static final char MESSAGE = 'm';
  public static final char COMMAND = 'c';
  public static final char QUIT = 'q';
}

public class Client {
  private static final String QUIT_MSG = "/quit";
  
  private final Scanner sc;
  private final String addr;
  private final int port;

  private Socket s = null;
  private DataInputStream in = null;
  private DataOutputStream out = null;
  private String name;

  public Client(String addr, int port, Scanner sc) {
    this.addr = addr;
    this.port = port;
    this.sc = sc;

    run();
  }

  private void run() {
    acceptName();
    if (!connectToServer())
      return;
    while (sendMessage(acceptMessage()))
      displayServerMessages();
    disconnect();
  }

  private void acceptName() {
    System.out.println("[] Enter name: ");
    name = sc.nextLine();
    // can add validation in future
  }

  private boolean connectToServer() {
    System.out.println("[] Connecting...");
    try {
      s = new Socket(addr, port);
      System.out.println("[] Connected");

      out = new DataOutputStream(s.getOutputStream());
      in = new DataInputStream(s.getInputStream());

      writeToServer(SendType.NAME, name);
      System.out.println("[] Name set");

      return true;
    } catch (UnknownHostException u) {
      System.out.println(u);
    } catch (IOException i) {
      System.out.println(i);
    }
    return false;
  }

  private String acceptMessage() {
    System.out.println("> ");
    return sc.nextLine();
    // can add validation in future
  }

  // returns false if user wants to quit
  private boolean sendMessage(String m) {
    if (m.equals(QUIT_MSG)) {
      writeToServer(SendType.QUIT, "");
      return false;
    }

    if (m.length() > 0) {
      writeToServer(SendType.MESSAGE, m);
      // add option to send command
      System.out.println("_..");
    } else {
      System.out.println("_.");
    }
    return true;
  }

  private void writeToServer(char type, String data) {
    try {
      String toSend = type + "|";
      if (data.length() > 0)
        toSend += " " + data;
      out.writeUTF(toSend);
    } catch (IOException i) {
      System.out.println(i);
    }
  }

  private void displayServerMessages() {
    try {
      while (in.available() > 0) {
        System.out.println(in.readUTF());
      }
    } catch (IOException i) {
      System.out.println(i);
    }
  }

  private void disconnect() {
    try {
      sc.close();
      out.close();
      s.close();
    } catch (IOException i) {
      System.out.println(i);
    }
  }
}
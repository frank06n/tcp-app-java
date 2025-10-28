package org.example;

import java.util.Scanner;
import java.io.*;
import java.net.*;

public class Client {

  // Initialize socket and input/output streams
  private Socket s = null;
  private Scanner in = null;
  private DataOutputStream out = null;

  public Client(String addr, int port, Scanner sc) {
    // Establish a connection
    try {
      s = new Socket(addr, port);
      System.out.println("Connected");

      // Takes input from terminal
      in = sc;

      // Sends output to the socket
      out = new DataOutputStream(s.getOutputStream());
    } catch (UnknownHostException u) {
      System.out.println(u);
      return;
    } catch (IOException i) {
      System.out.println(i);
      return;
    }

    // String to read message from input
    String m = "";

    // Keep reading until "Over" is input
    while (!m.equals("Over")) {
      try {
        m = in.nextLine();
        out.writeUTF(m);
      } catch (IOException i) {
        System.out.println(i);
      }
    }

    // Close the connection
    try {
      in.close();
      out.close();
      s.close();
    } catch (IOException i) {
      System.out.println(i);
    }
  }
}
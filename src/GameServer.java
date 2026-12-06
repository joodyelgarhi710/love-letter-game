import java.io.IOException;
import java.net.ServerSocket;

public class GameServer {
    public static void main(String[] args) {
        System.out.println("Waiting for players...");
       try{
           ServerSocket serverSocket = new ServerSocket(9806);
           while (true) {
               new PlayerHandler(serverSocket.accept()).start(); //Waits for a player to connect. When a player does connect, it creates a new PlayerHandler to manage that player.

           }
       } catch (IOException e) {
           e.printStackTrace();
       }


    }
}

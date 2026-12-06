import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
// input stream for reading data
// output stream for writing/sending data
public class ProbeC {
    public static void main(String[] args) {
       try
       {
           System.out.println("Client started");
           Socket socket = new Socket("localhost", 9806); // ip adress and port number
           BufferedReader userInput = new BufferedReader(new InputStreamReader(System.in));// System in an an input stream object and reads one byte of data at a time and InputStreamReader takes the byte stream and gives a character stream (one character at a time) and a BufferedReader can read an entire string at a time [reads a string from the keyboard]
           System.out.println("Enter a string");
           String str = userInput.readLine(); // saves the entered string in str
           PrintWriter out = new PrintWriter(socket.getOutputStream(),true);//output stream to send the data
           out.println(str);//actually sends the data to the server
           BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));//first we need to read the string that came back from the server
           System.out.println(in.readLine());//print the data



       } catch (IOException e)
       {
           e.printStackTrace();
       }
    }
}

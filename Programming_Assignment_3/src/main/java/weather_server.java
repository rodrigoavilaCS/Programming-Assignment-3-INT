import org.apache.http.HttpEntity;
import org.apache.http.HttpStatus;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.client.utils.URIBuilder;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.*;
import java.net.*;
import java.nio.charset.Charset;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

//command to install maven: sudo apt-get install maven
//command to run server: mvn exec:java -Dexec.mainClass=weather_server -Dexec.args="Insert-PortNum-Here"

public class weather_server {
    public static void main(String[] args) throws IOException{
        //Flag to keep connection open
        boolean t = true;

        //Socket that receives the initial request from the client
        ServerSocket sWelcome = new ServerSocket(Integer.parseInt(args[0]));

        //Allows for messages to come from client
        BufferedReader inFromClient;

        //Allows for messages to go out to client
        BufferedWriter outToClient;

        //Initialize all weather forecast information
        String apiEndPoint = "https://weather.visualcrossing.com/VisualCrossingWebServices/rest/services/timeline/";
        String location = ""; //Get from client *NOT IMPLEMENTED YET*
        String startDate = ""; //Get from client *NOT IMPLEMENTED YET*
        String endDate = ""; //Get from client
        String unitGroup = "us"; //Can be us, metric, uk (Hardcoded us)
        String apiKey = "9833KM98AZCGZLNP4ZMMK8E3W";

        //Keeps server on, allows for multiple request from the client
        while (t)
        {
            try
            {
                //Initialize client socket and buffers
                /*This is the connection socket responsible
                  for the data transmission between the client and the server
                */
                Socket sConnect = sWelcome.accept();
                inFromClient = new BufferedReader(new InputStreamReader(sConnect.getInputStream()));
                outToClient = new BufferedWriter(new OutputStreamWriter(sConnect.getOutputStream()));

                //Initial message
                outToClient.write("Server: Hello, Welcome to the Weather Forecast Application! Please specify your weather forecast area of interest");
                /*New line ('\n') and flush are used in order to get the buffers to
                  print out the messages without having to fill up
                 */
                outToClient.newLine();
                outToClient.flush();

                //This is responsible for processing client messages until client sends "bye" message
                while (t)
                {
                    location = inFromClient.readLine();
                    System.out.println("Client: " + location);

                    //Termination case
                    if (location.equalsIgnoreCase("bye"))
                    {
                        outToClient.write("Server: disconnected");
                        outToClient.newLine();
                        outToClient.flush();
                        break;
                    }

                    StringBuilder weatherBuilder = new StringBuilder(apiEndPoint);
                    //Continue building url string
                    weatherBuilder.append(location);
                    URIBuilder b = new URIBuilder(weatherBuilder.toString());
                    b.setParameter("unitGroup", unitGroup).setParameter("key", apiKey);
                    weatherBuilder.append("?").append(b);

                    //HTTP protocol variables
                    HttpGet get = new HttpGet(b.build());
                    CloseableHttpClient client = HttpClients.createDefault();
                    CloseableHttpResponse response = client.execute(get);

                    //Gather results with HTTP protocol
                    String results = "";
                    try
                    {
                        if (response.getStatusLine().getStatusCode() != HttpStatus.SC_OK) {
                            System.out.printf("Bad response status code:%d%n", response.getStatusLine().getStatusCode());
                            return;
                        }

                        HttpEntity entity = response.getEntity();
                        if (entity != null)
                        {
                            results = EntityUtils.toString(entity, Charset.forName("utf-8"));
                        }

                    }
                    finally
                    {
                        response.close();
                    }

                    //Check for error in results
                    if (results == null || results.isEmpty())
                    {
                        System.out.println("No data received");
                        return;
                    }

                    String temp = "";

                    //Gather data from JSON file
                    JSONObject r = new JSONObject(results);
                    ZoneId z = ZoneId.of(r.getString("timezone"));

                    //Builds string that is formed into a weather forecast table
                    temp = "Weather data for: " + r.getString("resolvedAddress");
                    outToClient.write(temp);
                    outToClient.newLine();
                    outToClient.flush();
                    JSONArray values = r.getJSONArray("days");

                    temp = "Date\t\tMaxTemp\tMinTemp\tPrecip\tSource";
                    outToClient.write(temp);
                    outToClient.newLine();
                    outToClient.flush();
                    for (int i = 0; i < values.length(); i++)
                    {
                        JSONObject dayValue = values.getJSONObject(i);
                        ZonedDateTime dateTime = ZonedDateTime.ofInstant(Instant.ofEpochSecond(dayValue.getLong("datetimeEpoch")), z);

                        double maxTemp = dayValue.getDouble("tempmax");
                        double minTemp = dayValue.getDouble("tempmin");
                        double precip = dayValue.getDouble("precip");
                        String source = dayValue.getString("source");
                        temp = dateTime.format(DateTimeFormatter.ISO_LOCAL_DATE) + "\t";
                        temp += String.format("%.1f", maxTemp) + "\t";
                        temp += String.format("%.1f", minTemp) + "\t";
                        temp += String.format("%.1f", precip) + "\t";
                        temp += source;
                        outToClient.write(temp);
                        outToClient.newLine();
                        outToClient.flush();
                    }
                }

                //Takes care of all runaway processes
                sConnect.close();
                inFromClient.close();
                outToClient.close();
            }
            catch (IOException e) {
                e.printStackTrace();
            }
            catch (URISyntaxException e) {
                throw new RuntimeException(e);
            }
        }
    }
}

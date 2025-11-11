package com.mongolearning;

import java.io.BufferedReader;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import com.mongodb.ConnectionString;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import org.bson.Document;

//TIP To <b>Run</b> code, press <shortcut actionId="Run"/> or
// click the <icon src="AllIcons.Actions.Execute"/> icon in the gutter.
public class Main {
    public static void main(String[] args) {
        countEventsWithViews();
    }

    private static void countEventsWithViews(){
        ConnectionString connectionString = new ConnectionString("mongodb://localhost:27017"); // Or your Atlas connection string
        MongoClient mongoClient = MongoClients.create(connectionString);
        MongoDatabase db = mongoClient.getDatabase("december_analytics");
        MongoCollection<Document> collection = db.getCollection("session");
        long countTotal = collection.countDocuments();
        long countOfViews = collection.countDocuments(Filters.eq("event_type","view"));
        System.out.println("Out of " + countTotal + " documents; the number of documents with event_type as views is " + countOfViews);
    }

    private static  void insertToDB(){
        long a = System.currentTimeMillis();
        int batchSize = 1_000;
        List<Document> sessionListMap= new ArrayList<>();
        int lineNum = 0;
        String[] headers = new String[9];
        ConnectionString connectionString = new ConnectionString("mongodb://localhost:27017"); // Or your Atlas connection string
        MongoClient mongoClient = MongoClients.create(connectionString);
        MongoDatabase db = mongoClient.getDatabase("december_analytics");
        MongoCollection<Document> collection = db.getCollection("session");
        collection.drop();
        try (BufferedReader br = new BufferedReader(new FileReader("src/main/java/com/mongolearning/2019-Dec.csv"))){
            String line;
            while ((line = br.readLine()) != null){
                if (lineNum == 0){
                    headers = line.split(",");
                }
                else{
                    Document sessionMap = createMap(headers, line.split(","));
                    sessionListMap.add(sessionMap);
                    if (lineNum % (batchSize + 1) == 0) {
                        // clear the buffer
                        collection.insertMany(sessionListMap);
                        sessionListMap = new ArrayList<>();
//                        break;
                    }
                }
                lineNum++;
            }
            collection.insertMany(sessionListMap);
        }
        catch (Exception e){
            System.out.println(e.getMessage());
        }
        System.out.println("For batch size " + batchSize + " || time taken = " + (System.currentTimeMillis() - a) + " milis");
    }
    private static Document createMap(String[] headers, String[] line){
        HashMap<String, String> tMap = new HashMap<>();
        for (int i = 0; i < headers.length; i++){
            tMap.put(headers[i], line[i]);
        }
        return new Document(tMap);
    }
}
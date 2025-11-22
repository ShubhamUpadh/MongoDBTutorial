package com.mongolearning;

import java.io.BufferedReader;
import java.io.FileReader;
import java.util.*;

import com.mongodb.ConnectionString;
import com.mongodb.client.*;
import com.mongodb.client.model.*;
import org.bson.Document;
import org.bson.conversions.Bson;

import javax.print.Doc;

//TIP To <b>Run</b> code, press <shortcut actionId="Run"/> or
// click the <icon src="AllIcons.Actions.Execute"/> icon in the gutter.
public class Main {
    public static void main(String[] args) {
        ConnectionString connectionString = new ConnectionString("mongodb://localhost:27017"); // Or your Atlas connection string
        MongoClient mongoClient = MongoClients.create(connectionString);
        MongoDatabase db = mongoClient.getDatabase("december_analytics");
        MongoCollection<Document> collection = db.getCollection("session");
//        countEventsWithViews();
//        countEventForUserID(collection);
//        getAllEventsForADate(collection);
//        getAllEventsForASession(collection);
//        getAllEventsForABrand(collection);
//        getAllUniqueEventTypes(collection);
//        getEventCount(collection);
//        getSessionPerUser(collection);
//        getEachEventCount(collection);
        getMostFrequentBrand(collection);
    }

    private static void getMostFrequentBrand(MongoCollection<Document> collection) {
        List<Bson> pipeline = Arrays.asList(
                Aggregates.match(Filters.eq("event_type","view")),
                Aggregates.group("$brand", Accumulators.addToSet("session", "$user_session")),
                Aggregates.project(
                        Projections.fields(
                                Projections.computed("brand","$_id"),
                                Projections.computed("number_of_views", new Document("$size","$session")),
                                Projections.excludeId()
                        )
                ),
                Aggregates.sort(Sorts.descending("number_of_views")),
                Aggregates.limit(5)
        );

        AggregateIterable<Document> queryRes = collection.aggregate(pipeline);

        for (Document q : queryRes) {
            System.out.println(q);
        }
    }

    private static void getEachEventCount(MongoCollection<Document> collection) {
        List<Bson> pipeline = Arrays.asList(
                Aggregates.group("$event_type", Accumulators.addToSet("session", "$user_session")),
                Aggregates.project(
                        Projections.fields(
                                Projections.computed("event_type","$_id"),
                                Projections.computed("number_of_events", new Document("$size","$session")),
                                Projections.excludeId()
                        )
                ),
                Aggregates.sort(Sorts.descending("number_of_events"))
        );

        AggregateIterable<Document> queryRes = collection.aggregate(pipeline);

        for (Document q : queryRes) {
            System.out.println(q);
        }
    }

    private  static void getSessionPerUser(MongoCollection<Document> collection) {
        List<Bson> pipeline = Arrays.asList(
                Aggregates.group("$user_id", Accumulators.addToSet("count_of_sessions", "$user_session")),
                Aggregates.project(Projections.fields(
                        Projections.computed("user_id", "$_id"),
                        Projections.computed("number_of_session", new Document("$size","$count_of_sessions")),
                        Projections.excludeId()
                )),
                Aggregates.sort(Sorts.descending("number_of_session"))
        );

        AggregateIterable<Document> queryRes = collection.aggregate(pipeline);

        for (Document doc : queryRes){
            System.out.println(doc);
        }

    }

    private static void getEventCount(MongoCollection<Document> collection) {
        Long query = collection.countDocuments();
        System.out.println(query);
    }

    private static void getAllUniqueEventTypes(MongoCollection<Document> collection) {
        DistinctIterable<String> query = collection.distinct("event_type", String.class);
        for (String s : query) {
            System.out.println(s);
        }
    }

//    private static void getAllEventsForADate(MongoCollection<Document> collection) {
//        List<Document> query = collection.find(
//                Filters.lt("event_time","2019-12-01 00:00:00 UTC")
//                Filters.gt("event_time","2019-12-01 00:00:00 UTC")
//                );
//    }
    private static void getAllEventsForABrand(MongoCollection<Document> collection) {
        FindIterable<Document> query = collection.find(
                Filters.eq("brand", "cnd")
        );
        for (Document d : query) {
            System.out.println(d);
        }
    }
    private static void getAllEventsForASession(MongoCollection<Document> collection) {
        FindIterable<Document> query = collection.find(
                Filters.eq("user_session", "51d85cb0-897f-48d2-918b-ad63965c12dc")
        );
        for (Document d : query) {
            System.out.println(d);
        }
    }

    private static void countEventForUserID(MongoCollection<Document> collection) {
        System.out.println("The number of events for userId " + collection.countDocuments(Filters.eq("user_id","576802932")));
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
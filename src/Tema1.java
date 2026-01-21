import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

public class Tema1 {
    public static CyclicBarrier barrier;

    public static int NUMBER_OF_THREADS;
    public static List<String> articleFiles = new ArrayList<>(); // lista cu caile spre fisierele cu articolele
    public static List<String> auxiliarFiles = new ArrayList<>(); // lista cu caile spre fisierele cu articolele

    public static AtomicInteger index = new AtomicInteger(0);
    public static AtomicBoolean activeTask = new AtomicBoolean(false);

    public static List<Article> articles = Collections.synchronizedList(new ArrayList<>());

    // eliminare duplicate
    public static ConcurrentHashMap<String, Integer> uuidMap = new ConcurrentHashMap<String, Integer>();
    public static ConcurrentHashMap<String, Integer> titleMap = new ConcurrentHashMap<String, Integer>();
    public static List<Article> filteredArticles = Collections.synchronizedList(new ArrayList<>());

    // auxiliare
    public static List<String> languages = Collections.synchronizedList(new ArrayList<>());
    public static List<String> categories = Collections.synchronizedList(new ArrayList<>());
    public static List<String> linkingWords = Collections.synchronizedList(new ArrayList<>());

    // organizare articole
    public static ConcurrentHashMap<String, List<Article>> categoryMap = new ConcurrentHashMap<>();
    public static ConcurrentHashMap<String, List<Article>> languageMap = new ConcurrentHashMap<>();
    public static ConcurrentHashMap<String, Integer> keywords = new ConcurrentHashMap<>();

    // rapoarte statistice
    public static ConcurrentHashMap<String, Integer> bestAuthor = new ConcurrentHashMap<>();
    public static ConcurrentHashMap<String, Integer> topLanguage = new ConcurrentHashMap<>();
    public static ConcurrentHashMap<String, Integer> topCategory = new ConcurrentHashMap<>();
    public static Article mostRecentArticle = null;
    public static Map.Entry<String, Integer> topKeywordEn = null;

    private static void readArgumentsFile(String path, List<String> files) throws Exception{
        File file = new File(path);
        String parentDirectory = file.getParent();

        try (BufferedReader br = new BufferedReader(new FileReader(path))) {
            int lines = Integer.parseInt(br.readLine());
            for (int i = 0; i < lines; i++) {
                String line = br.readLine();
                File file1 = new File(parentDirectory + File.separator + line);

                files.add(file1.getAbsolutePath());
            }
        }
    }

    public static void main(String[] args) {
        // parsare argumente
        NUMBER_OF_THREADS = Integer.parseInt(args[0]);
        String articlesFilePath = args[1];
        String auxiliarsFilePath = args[2];

        // citire fisiere
        try {
            readArgumentsFile(articlesFilePath, articleFiles);
            readArgumentsFile(auxiliarsFilePath, auxiliarFiles);
        } catch (Exception e){
            e.printStackTrace();
        }

        barrier = new CyclicBarrier(NUMBER_OF_THREADS);
        Task[] t = new Task[NUMBER_OF_THREADS];

        for (int i = 0; i < NUMBER_OF_THREADS; ++i) {
            t[i] = new Task(i);
            t[i].start();
        }

        for (int i = 0; i < NUMBER_OF_THREADS; ++i) {
            try {
                t[i].join();
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
    }
}
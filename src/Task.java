import java.io.*;
import java.util.*;
import java.util.concurrent.BrokenBarrierException;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

public class Task extends Thread {

    private int id;
    ObjectMapper mapper = new ObjectMapper();

    public Task(int id) {
        this.id = id;
    }

    public void processArticleFiles() {
        int len = Tema1.articleFiles.size();
        int index = Tema1.index.getAndIncrement();

        while (index < len) {
            String fileName = Tema1.articleFiles.get(index);
            File file = new File(fileName);

            try {
                List<Article> currentArticles = mapper.readValue(file, new TypeReference<List<Article>>(){});
                Tema1.articles.addAll(currentArticles);

                // map-uri pt duplicate
                for(Article article : currentArticles) {
                    synchronized (Tema1.uuidMap) {
                        if (Tema1.uuidMap.containsKey(article.uuid)) {
                            Tema1.uuidMap.put(article.uuid, Tema1.uuidMap.get(article.uuid) + 1);
                        } else {
                            Tema1.uuidMap.put(article.uuid, 1);
                        }
                    }

                    synchronized(Tema1.titleMap) {
                        if (Tema1.titleMap.containsKey(article.title)) {
                            Tema1.titleMap.put(article.title, Tema1.titleMap.get(article.title) + 1);
                        } else {
                            Tema1.titleMap.put(article.title, 1);
                        }
                    }
                }
            }
            catch (Exception e) {
                e.printStackTrace();
            }

            index = Tema1.index.getAndIncrement();
        }
    }

    public void processAuxiliarFiles() {
        int len = Tema1.auxiliarFiles.size();
        int index = Tema1.index.getAndIncrement();

        while (index < len) {
            String fileName = Tema1.auxiliarFiles.get(index);
            File file = new File(fileName);

            try (BufferedReader br = new BufferedReader(new FileReader(file))) {
                int lines = Integer.parseInt(br.readLine());
                if (index == 0) { // languages
                    for (int i = 0; i < lines; i++) {
                        String line = br.readLine();
                        Tema1.languages.add(line);
                    }
                }
                else if (index == 1) { // categories
                    for (int i = 0; i < lines; i++) {
                        String line = br.readLine();
                        Tema1.categories.add(line);
                    }
                } else { // linking words
                    for (int i = 0; i < lines; i++) {
                        String line = br.readLine();
                        Tema1.linkingWords.add(line);
                    }
                }

            }
            catch (Exception e) {
                e.printStackTrace();
            }

            index = Tema1.index.getAndIncrement();
        }
    }

    public void eraseDuplicates() {
        int len = Tema1.articles.size();

        int start = (int) ((long) id * len / Tema1.NUMBER_OF_THREADS);
        int end = (int) ((long) (id + 1) * len / Tema1.NUMBER_OF_THREADS);
        if (id == Tema1.NUMBER_OF_THREADS - 1) {
            end = len;
        }

        for (int i = start; i < end; i++) {
            Article article = Tema1.articles.get(i);
            if (Tema1.uuidMap.get(article.uuid) == 1 && Tema1.titleMap.get(article.title) == 1) {
                Tema1.filteredArticles.add(article);
            }
        }
    }

    public void organizeCategories() {
        int len = Tema1.filteredArticles.size();

        int start = (int) ((long) id * len / Tema1.NUMBER_OF_THREADS);
        int end = (int) ((long) (id + 1) * len / Tema1.NUMBER_OF_THREADS);
        if (id == Tema1.NUMBER_OF_THREADS - 1) {
            end = len;
        }

        // adaugare articole in map
        for (int i = start; i < end; i++) {
            Article article = Tema1.filteredArticles.get(i);

            for (String category : Tema1.categories) {
                if (article.categories.contains(category)) {
                    Tema1.categoryMap.computeIfAbsent(category,k -> Collections.synchronizedList(new ArrayList<>())).add(article);
                }
            }
        }

        try {
            Tema1.barrier.await();
        } catch (BrokenBarrierException | InterruptedException e) {
            e.printStackTrace();
        }

        // creare fisiere output + afisare
        int categoryCount = Tema1.categories.size();
        int index = Tema1.index.getAndIncrement();

        while (index < categoryCount) {
            String category = Tema1.categories.get(index);
            List<Article> categoryArticles = Tema1.categoryMap.get(category);

            // verific sa am articole in categorie ca sa nu creez fisiere in plus
            if (categoryArticles != null && categoryArticles.size() > 0) {
                categoryArticles.sort((art1, art2) -> art1.uuid.compareTo(art2.uuid));

                // creare nume pt fisier
                String fileName = category.replace(",","");
                fileName = fileName.replace(" ","_");
                fileName = fileName + ".txt";

                try (BufferedWriter bw = new BufferedWriter(new FileWriter(fileName))){
                    for (Article article : categoryArticles) {
                        bw.write(article.uuid + "\n");
                    }
                } catch (IOException e){
                    e.printStackTrace();
                }
            }

            index = Tema1.index.getAndIncrement();
        }

    }

    public void organizeLanguages() {
        int len = Tema1.filteredArticles.size();

        int start = (int) ((long) id * len / Tema1.NUMBER_OF_THREADS);
        int end = (int) ((long) (id + 1) * len / Tema1.NUMBER_OF_THREADS);
        if (id == Tema1.NUMBER_OF_THREADS - 1) {
            end = len;
        }

        // adaugare articole in map
        for (int i = start; i < end; i++) {
            Article article = Tema1.filteredArticles.get(i);

            if (Tema1.languages.contains(article.language)) {
                Tema1.languageMap.computeIfAbsent(article.language,k -> Collections.synchronizedList(new ArrayList<>())).add(article);
            }
        }
        try {
            Tema1.barrier.await();
        } catch (BrokenBarrierException | InterruptedException e) {
            e.printStackTrace();
        }

        // creare fisiere output + afisare
        int languagesCount = Tema1.languages.size();
        int index = Tema1.index.getAndIncrement();

        while (index < languagesCount) {
            String language = Tema1.languages.get(index);
            List<Article> languageArticles = Tema1.languageMap.get(language);

            // verific sa am articole cu limba curenta ca sa nu creez fisiere in plus
            if (languageArticles != null && languageArticles.size() > 0) {
                languageArticles.sort((art1, art2) -> art1.uuid.compareTo(art2.uuid));

                // creare nume pt fisier
                String fileName = language + ".txt";

                try (BufferedWriter bw = new BufferedWriter(new FileWriter(fileName))){
                    for (Article article : languageArticles) {
                        bw.write(article.uuid + "\n");
                    }
                } catch (IOException e){
                    e.printStackTrace();
                }
            }

            index = Tema1.index.getAndIncrement();
        }

    }

    public void allArticles() {
        if (Tema1.activeTask.compareAndSet(false, true)) {
            // sortare articole
            List<Article> sortedArticles = new ArrayList<>(Tema1.filteredArticles);

            sortedArticles.sort((art1, art2) -> {
                if (!art1.published.equals(art2.published)) {
                    return art2.published.compareTo(art1.published);
                } else {
                    return art1.uuid.compareTo(art2.uuid);
                }
            });

            // afisare
            String fileName = "all_articles.txt";

            try (BufferedWriter bw = new BufferedWriter(new FileWriter(fileName))){
                for (Article article : sortedArticles) {
                    // retinere cel mai recent articol
                    if (Tema1.mostRecentArticle == null) {
                        Tema1.mostRecentArticle = article;
                    }

                    bw.write(article.uuid + " " + article.published + "\n");
                }
            } catch (IOException e){
                Tema1.activeTask.set(false);
                e.printStackTrace();
            }

            Tema1.activeTask.set(false);
        }
    }

    public void keywordsCounter() {
        int len = Tema1.filteredArticles.size();
        int index = Tema1.index.getAndIncrement();

        while (index < len) {
            Article article = Tema1.filteredArticles.get(index);
            if (!article.language.equals("english")) {
                index = Tema1.index.getAndIncrement();
                continue;
            }

            // extragere cuvinte
            String text = article.text.replaceAll("[\\t\\n\\r]+", " ");
            text = text.toLowerCase();
            text = text.replaceAll("[^a-z ]", "");
            String[] articleWords = text.split(" ");
            Set<String> words = new HashSet<>(Arrays.asList(articleWords));

            // parcurgere cuvinte articol
            for(String word: words) {
                if (word.isEmpty() || Tema1.linkingWords.contains(word)) {
                    continue;
                }

                synchronized (Tema1.keywords) {
                    if (Tema1.keywords.containsKey(word)) {
                        Tema1.keywords.put(word, Tema1.keywords.get(word) + 1);
                    } else {
                        Tema1.keywords.put(word, 1);
                    }
                }
            }

            index = Tema1.index.getAndIncrement();
        }

        try {
            Tema1.barrier.await();
        } catch (BrokenBarrierException | InterruptedException e) {
            e.printStackTrace();
        }


        if (Tema1.activeTask.compareAndSet(false, true)) {
            // sortare cuvinte
            List<java.util.Map.Entry<String, Integer>> sortedKeywords = new ArrayList<>(Tema1.keywords.entrySet());

            sortedKeywords.sort((kw1, kw2) -> {
                if (!kw1.getValue().equals(kw2.getValue())) {
                    return kw2.getValue().compareTo(kw1.getValue());
                } else {
                    return kw1.getKey().compareTo(kw2.getKey());
                }
            });

            // afisare
            String fileName = "keywords_count.txt";

            try (BufferedWriter bw = new BufferedWriter(new FileWriter(fileName))){
                for (Map.Entry<String, Integer> kw : sortedKeywords) {
                    // retinere top keyword
                    if (Tema1.topKeywordEn == null) {
                        Tema1.topKeywordEn = kw;
                    }
                    bw.write(kw.getKey() + " " + kw.getValue() + "\n");
                }
            } catch (IOException e){
                Tema1.activeTask.set(false);
                e.printStackTrace();
            }
            Tema1.activeTask.set(false);
        }
    }

    public void statisticalReports() {
        int len = Tema1.filteredArticles.size();

        int start = (int) ((long) id * len / Tema1.NUMBER_OF_THREADS);
        int end = (int) ((long) (id + 1) * len / Tema1.NUMBER_OF_THREADS);
        if (id == Tema1.NUMBER_OF_THREADS - 1) {
            end = len;
        }

        for (int i = start; i < end; i++) {
            Article article = Tema1.filteredArticles.get(i);

            synchronized (Tema1.bestAuthor) {
                if (Tema1.bestAuthor.containsKey(article.author)) {
                    Tema1.bestAuthor.put(article.author, Tema1.bestAuthor.get(article.author) + 1);
                } else {
                    Tema1.bestAuthor.put(article.author, 1);
                }
            }

            synchronized (Tema1.topLanguage) {
                if (Tema1.topLanguage.containsKey(article.language)) {
                    Tema1.topLanguage.put(article.language, Tema1.topLanguage.get(article.language) + 1);
                } else {
                    Tema1.topLanguage.put(article.language, 1);
                }
            }

            synchronized (Tema1.topCategory) {
                for (String category : Tema1.categories) {
                    if (article.categories.contains(category)) {
                        if (Tema1.topCategory.containsKey(category)) {
                            Tema1.topCategory.put(category, Tema1.topCategory.get(category) + 1);
                        } else {
                            Tema1.topCategory.put(category, 1);
                        }
                    }
                }
            }
        }

        try {
            Tema1.barrier.await();
        } catch (BrokenBarrierException | InterruptedException e) {
            e.printStackTrace();
        }

        // afisare
        if (Tema1.activeTask.compareAndSet(false, true)) {
            String fileName = "reports.txt";

            Map.Entry<String, Integer> best = null;

            try (BufferedWriter bw = new BufferedWriter(new FileWriter(fileName))) {
                bw.write("duplicates_found - " + (Tema1.articles.size() - Tema1.filteredArticles.size()) + "\n");
                bw.write("unique_articles - " + Tema1.filteredArticles.size() + "\n");

                best = new AbstractMap.SimpleEntry<>("", -1);
                for (Map.Entry<String, Integer> author : Tema1.bestAuthor.entrySet()) {
                    if (author.getValue() > best.getValue()) {
                        best = author;
                    } else if (author.getValue() == best.getValue()) {
                        if (author.getKey().compareTo(best.getKey()) < 0) {
                            best = author;
                        }
                    }
                }
                bw.write("best_author - " + best.getKey() + " " + best.getValue() + "\n");

                best = new AbstractMap.SimpleEntry<>("", -1);
                for (Map.Entry<String, Integer> language : Tema1.topLanguage.entrySet()) {
                    if (language.getValue() > best.getValue()) {
                        best = language;
                    } else if (language.getValue() == best.getValue()) {
                        if (language.getKey().compareTo(best.getKey()) < 0) {
                            best = language;
                        }
                    }
                }
                bw.write("top_language - " + best.getKey() + " " + best.getValue() + "\n");

                best = new AbstractMap.SimpleEntry<>("", -1);
                for (Map.Entry<String, Integer> category : Tema1.topCategory.entrySet()) {
                    if (category.getValue() > best.getValue()) {
                        best = category;
                    } else if (category.getValue() == best.getValue()) {
                        if (category.getKey().compareTo(best.getKey()) < 0) {
                            best = category;
                        }
                    }
                }
                bw.write("top_category - " + best.getKey().replace(",","").replace(" ","_") + " " + best.getValue()  + "\n");

                bw.write("most_recent_article - " + Tema1.mostRecentArticle.published + " " + Tema1.mostRecentArticle.url + "\n");
                bw.write("top_keyword_en - " + Tema1.topKeywordEn.getKey() + " " + Tema1.topKeywordEn.getValue() + "\n");
            } catch (IOException e) {
                Tema1.activeTask.set(false);
                e.printStackTrace();
            }

            Tema1.activeTask.set(false);
        }
    }

    public void run() {
        try {
            processArticleFiles();
            try {
                Tema1.barrier.await();
            } catch (BrokenBarrierException | InterruptedException e) {
                e.printStackTrace();
            }
            if (id == 0) {
                Tema1.index.set(0);
            }
            try {
                Tema1.barrier.await();
            } catch (BrokenBarrierException | InterruptedException e) {
                e.printStackTrace();
            }

            processAuxiliarFiles();
            try {
                Tema1.barrier.await();
            } catch (BrokenBarrierException | InterruptedException e) {
                e.printStackTrace();
            }
            if (id == 0) {
                Tema1.index.set(0);
            }
            try {
                Tema1.barrier.await();
            } catch (BrokenBarrierException | InterruptedException e) {
                e.printStackTrace();
            }

            // eliminare articole duplicate
            eraseDuplicates();
            try {
                Tema1.barrier.await();
            } catch (BrokenBarrierException | InterruptedException e) {
                e.printStackTrace();
            }

            // sortare categorii
            organizeCategories();
            try {
                Tema1.barrier.await();
            } catch (BrokenBarrierException | InterruptedException e) {
                e.printStackTrace();
            }
            if (id == 0) {
                Tema1.index.set(0);
            }
            try {
                Tema1.barrier.await();
            } catch (BrokenBarrierException | InterruptedException e) {
                e.printStackTrace();
            }

            // sortare limbi
            organizeLanguages();
            try {
                Tema1.barrier.await();
            } catch (BrokenBarrierException | InterruptedException e) {
                e.printStackTrace();
            }
            if (id == 0) {
                Tema1.index.set(0);
            }
            try {
                Tema1.barrier.await();
            } catch (BrokenBarrierException | InterruptedException e) {
                e.printStackTrace();
            }

            // all_articles file
            allArticles();
            try {
                Tema1.barrier.await();
            } catch (BrokenBarrierException | InterruptedException e) {
                e.printStackTrace();
            }

            // keywords_count file
            keywordsCounter();
            try {
                Tema1.barrier.await();
            } catch (BrokenBarrierException | InterruptedException e) {
                e.printStackTrace();
            }
            if (id == 0) {
                Tema1.index.set(0);
            }
            try {
                Tema1.barrier.await();
            } catch (BrokenBarrierException | InterruptedException e) {
                e.printStackTrace();
            }

            // statistical reports
            statisticalReports();
            try {
                Tema1.barrier.await();
            } catch (BrokenBarrierException | InterruptedException e) {
                e.printStackTrace();
            }
        }
        catch (Exception e) {
            e.printStackTrace();
        }
    }
}
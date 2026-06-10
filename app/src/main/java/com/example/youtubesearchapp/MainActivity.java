package com.example.youtubesearchapp;

import android.os.AsyncTask;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {

    EditText searchEditText;
    Button searchButton;
    ProgressBar progressBar;
    TextView messageTextView;
    RecyclerView videosRecyclerView;

    ArrayList<Video> videoList;
    VideoAdapter videoAdapter;

    String apiKey = "AIzaSyAEk7F_bbhTFUWxwJXDn5fzxviwCJYk7EY";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        searchEditText = findViewById(R.id.searchEditText);
        searchButton = findViewById(R.id.searchButton);
        progressBar = findViewById(R.id.progressBar);
        messageTextView = findViewById(R.id.messageTextView);
        videosRecyclerView = findViewById(R.id.videosRecyclerView);

        videoList = new ArrayList<>();
        videoAdapter = new VideoAdapter(videoList);

        videosRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        videosRecyclerView.setAdapter(videoAdapter);

        searchButton.setOnClickListener(v -> startSearch());

        searchEditText.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                startSearch();
                return true;
            }
            return false;
        });
    }

    private void startSearch() {
        String query = searchEditText.getText().toString().trim();

        if (query.isEmpty()) {
            videoList.clear();
            videoAdapter.notifyDataSetChanged();
            messageTextView.setText("Please enter a search query");
            return;
        }

        new YouTubeSearchTask().execute(query);
    }

    private class YouTubeSearchTask extends AsyncTask<String, Void, String> {

        @Override
        protected void onPreExecute() {
            progressBar.setVisibility(View.VISIBLE);
            messageTextView.setText("");
            videoList.clear();
            videoAdapter.notifyDataSetChanged();
        }

        @Override
        protected String doInBackground(String... strings) {
            try {
                String query = URLEncoder.encode(strings[0], "UTF-8");

                String urlString = "https://www.googleapis.com/youtube/v3/search"
                        + "?part=snippet"
                        + "&type=video"
                        + "&q=" + query
                        + "&maxResults=10"
                        + "&key=" + apiKey;

                URL url = new URL(urlString);
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);

                int responseCode = connection.getResponseCode();

                BufferedReader reader;
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                } else {
                    reader = new BufferedReader(new InputStreamReader(connection.getErrorStream()));
                }

                StringBuilder result = new StringBuilder();
                String line;

                while ((line = reader.readLine()) != null) {
                    result.append(line);
                }

                reader.close();
                connection.disconnect();

                return result.toString();

            } catch (Exception e) {
                return null;
            }
        }

        @Override
        protected void onPostExecute(String result) {
            progressBar.setVisibility(View.GONE);

            if (result == null) {
                messageTextView.setText("Network error. Please check your internet connection.");
                return;
            }

            try {
                JSONObject jsonObject = new JSONObject(result);

                if (jsonObject.has("error")) {
                    messageTextView.setText("API error. Please check the API key.");
                    return;
                }

                JSONArray items = jsonObject.getJSONArray("items");

                if (items.length() == 0) {
                    messageTextView.setText("No results found.");
                    return;
                }

                for (int i = 0; i < items.length(); i++) {
                    JSONObject item = items.getJSONObject(i);
                    JSONObject snippet = item.getJSONObject("snippet");

                    String title = snippet.optString("title", "No title");
                    String description = snippet.optString("description", "No description");
                    String publishTime = snippet.optString("publishedAt", "No date");
                    String channelTitle = snippet.optString("channelTitle", "No channel");

                    String thumbnailUrl = "";
                    if (snippet.has("thumbnails")) {
                        JSONObject thumbnails = snippet.getJSONObject("thumbnails");

                        if (thumbnails.has("medium")) {
                            thumbnailUrl = thumbnails.getJSONObject("medium").optString("url", "");
                        } else if (thumbnails.has("default")) {
                            thumbnailUrl = thumbnails.getJSONObject("default").optString("url", "");
                        }
                    }

                    videoList.add(new Video(title, description, publishTime, channelTitle, thumbnailUrl));
                }

                videoAdapter.notifyDataSetChanged();
                messageTextView.setText("Results: " + videoList.size());

            } catch (Exception e) {
                messageTextView.setText("Error while reading data.");
            }
        }
    }
}
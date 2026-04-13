import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.io.*;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;

public class WeatherApp {

    private JFrame frame;
    private JTextField searchField;
    private JComboBox<City> cityComboBox;
    private DefaultComboBoxModel<City> comboBoxModel;

    private JLabel cityTitleLabel;
    private JLabel latLabel;
    private JLabel lonLabel;
    private JLabel tempLabel;
    private JLabel windLabel;
    private JLabel humidityLabel;
    private JLabel statusLabel;

    // Replace with your real API key if you want live weather
    private final String API_KEY = "7b87c1354a64461b24daae7b84dfbac2";

    private ArrayList<City> allCities = new ArrayList<>();

    public WeatherApp() {
        frame = new JFrame("Weather Based Outfit Picker");
        frame.setSize(520, 500);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLocationRelativeTo(null); // center screen

        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BorderLayout(15, 15));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        mainPanel.setBackground(new Color(245, 247, 250));

        // ===== Top Title =====
        JLabel title = new JLabel("Weather Based Outfit Picker", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 24));
        title.setForeground(new Color(33, 37, 41));

        JLabel subtitle = new JLabel("Select your city to view location-based weather", SwingConstants.CENTER);
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 14));
        subtitle.setForeground(new Color(100, 100, 100));

        JPanel topPanel = new JPanel(new GridLayout(2, 1, 5, 5));
        topPanel.setOpaque(false);
        topPanel.add(title);
        topPanel.add(subtitle);

        // ===== Search + Dropdown =====
        JPanel selectionPanel = new JPanel();
        selectionPanel.setLayout(new GridLayout(2, 1, 10, 10));
        selectionPanel.setOpaque(false);

        searchField = new JTextField();
        searchField.setFont(new Font("SansSerif", Font.PLAIN, 16));
        searchField.setBorder(BorderFactory.createTitledBorder("Search City"));

        comboBoxModel = new DefaultComboBoxModel<>();
        cityComboBox = new JComboBox<>(comboBoxModel);
        cityComboBox.setFont(new Font("SansSerif", Font.PLAIN, 16));

        selectionPanel.add(searchField);
        selectionPanel.add(cityComboBox);

        // ===== Weather Card =====
        JPanel weatherCard = new JPanel();
        weatherCard.setLayout(new GridLayout(7, 1, 10, 10));
        weatherCard.setBackground(Color.WHITE);
        weatherCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(220, 220, 220), 1),
                BorderFactory.createEmptyBorder(20, 20, 20, 20)
        ));

        cityTitleLabel = new JLabel("No city selected");
        cityTitleLabel.setFont(new Font("SansSerif", Font.BOLD, 22));
        cityTitleLabel.setForeground(new Color(30, 60, 114));

        latLabel = new JLabel("Latitude: ");
        lonLabel = new JLabel("Longitude: ");
        tempLabel = new JLabel("Temperature: ");
        windLabel = new JLabel("Wind Speed: ");
        humidityLabel = new JLabel("Humidity: ");
        statusLabel = new JLabel("Select a city to load weather");
        statusLabel.setForeground(new Color(120, 120, 120));

        Font infoFont = new Font("SansSerif", Font.PLAIN, 18);
        latLabel.setFont(infoFont);
        lonLabel.setFont(infoFont);
        tempLabel.setFont(infoFont);
        windLabel.setFont(infoFont);
        humidityLabel.setFont(infoFont);
        statusLabel.setFont(new Font("SansSerif", Font.ITALIC, 14));

        weatherCard.add(cityTitleLabel);
        weatherCard.add(latLabel);
        weatherCard.add(lonLabel);
        weatherCard.add(tempLabel);
        weatherCard.add(windLabel);
        weatherCard.add(humidityLabel);
        weatherCard.add(statusLabel);

        // ===== Add panels =====
        JPanel centerPanel = new JPanel(new BorderLayout(15, 15));
        centerPanel.setOpaque(false);
        centerPanel.add(selectionPanel, BorderLayout.NORTH);
        centerPanel.add(weatherCard, BorderLayout.CENTER);

        mainPanel.add(topPanel, BorderLayout.NORTH);
        mainPanel.add(centerPanel, BorderLayout.CENTER);

        frame.setContentPane(mainPanel);

        loadCities();
        setupSearch();
        setupCitySelection();

        frame.setVisible(true);
    }

    private void loadCities() {
        try {
            BufferedReader br = new BufferedReader(new FileReader("cities.csv"));
            String line;

            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",");
                String name = parts[0];
                double lat = Double.parseDouble(parts[1]);
                double lon = Double.parseDouble(parts[2]);

                City city = new City(name, lat, lon);
                allCities.add(city);
                comboBoxModel.addElement(city);
            }

            br.close();
        } catch (IOException e) {
            JOptionPane.showMessageDialog(frame, "Error loading cities.csv");
            e.printStackTrace();
        }
    }

    private void setupSearch() {
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) {
                filterCities();
            }

            public void removeUpdate(DocumentEvent e) {
                filterCities();
            }

            public void changedUpdate(DocumentEvent e) {
                filterCities();
            }
        });
    }

    private void filterCities() {
        String searchText = searchField.getText().toLowerCase();
        comboBoxModel.removeAllElements();

        for (City city : allCities) {
            if (city.getName().toLowerCase().contains(searchText)) {
                comboBoxModel.addElement(city);
            }
        }
    }

    private void setupCitySelection() {
        cityComboBox.addActionListener(e -> {
            City selectedCity = (City) cityComboBox.getSelectedItem();

            if (selectedCity != null) {
                cityTitleLabel.setText(selectedCity.getName());
                latLabel.setText("Latitude: " + selectedCity.getLat());
                lonLabel.setText("Longitude: " + selectedCity.getLon());

                getWeather(selectedCity.getLat(), selectedCity.getLon());
            }
        });
    }

    private void getWeather(double lat, double lon) {
        try {
            // If you want DEMO mode without API, uncomment these 4 lines and remove the rest of this method
            /*
            tempLabel.setText("Temperature: 22.5 °C");
            windLabel.setText("Wind Speed: 4.2 m/s");
            humidityLabel.setText("Humidity: 68 %");
            statusLabel.setText("Weather updated successfully");
            return;
            */

            String url = "https://api.openweathermap.org/data/2.5/weather?lat=" + lat +
                    "&lon=" + lon + "&appid=" + API_KEY + "&units=metric";

            HttpClient client = HttpClient.newHttpClient();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            String json = response.body();

            if (json.contains("\"cod\":401") || json.contains("\"message\"")) {
                tempLabel.setText("Temperature: Error");
                windLabel.setText("Wind Speed: Error");
                humidityLabel.setText("Humidity: Error");
                statusLabel.setText("Unable to fetch live weather");
                return;
            }

            String temp = extractValue(json, "\"temp\":", ",");
            String humidity = extractValue(json, "\"humidity\":", "}");
            String wind = extractValue(json, "\"speed\":", ",");

            tempLabel.setText("Temperature: " + temp + " °C");
            windLabel.setText("Wind Speed: " + wind + " m/s");
            humidityLabel.setText("Humidity: " + humidity + " %");
            statusLabel.setText("Weather updated successfully");

        } catch (Exception e) {
            tempLabel.setText("Temperature: Error");
            windLabel.setText("Wind Speed: Error");
            humidityLabel.setText("Humidity: Error");
            statusLabel.setText("Error fetching weather");
            e.printStackTrace();
        }
    }

    private String extractValue(String json, String key, String endChar) {
        int start = json.indexOf(key);
        if (start == -1) return "N/A";

        start += key.length();
        int end = json.indexOf(endChar, start);
        if (end == -1) return "N/A";

        return json.substring(start, end);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(WeatherApp::new);
    }
}
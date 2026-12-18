package cims.service;

import cims.enums.IncidentCategory;
import cims.enums.IncidentStatus;
import cims.enums.Severity;
import cims.model.Analyst;
import cims.model.Asset;
import cims.model.Identifiable;
import cims.model.Incident;
import cims.model.InvestigationLog;
import cims.model.NetworkDevice;
import cims.model.Person;
import cims.model.Reporter;
import cims.model.Server;
import cims.model.Workstation;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/** Saves all data in one text file and loads it again, so that nothing is lost when the program ends. */
public class StorageService {
    private final Path file;
    private final IncidentService incidentService;
    private final AssetService assetService;
    private final PersonService personService;

    public StorageService(Path file, IncidentService incidentService,
                          AssetService assetService, PersonService personService) {
        this.file = file;
        this.incidentService = incidentService;
        this.assetService = assetService;
        this.personService = personService;
    }

    public Path getFile() {
        return file;
    }

    public boolean hasSavedData() {
        return Files.exists(file);
    }

    /** Writes everything to the file. If this fails, the previous file stays as it was. */
    public void save() throws IOException {
        Properties data = new Properties();
        writeList(data, "analysts", personService.getAllAnalysts(), personService.getLastAnalystNumber());
        writeList(data, "reporters", personService.getAllReporters(), personService.getLastReporterNumber());
        writeList(data, "assets", assetService.getAllAssets(), assetService.getLastAssetNumber());
        writeList(data, "incidents", incidentService.getAllIncidents(), incidentService.getLastIncidentNumber());
        personService.getAllAnalysts().forEach(analyst -> writePerson(data, analyst));
        personService.getAllReporters().forEach(reporter -> writePerson(data, reporter));
        assetService.getAllAssets().forEach(asset -> writeAsset(data, asset));
        incidentService.getAllIncidents().forEach(incident -> writeIncident(data, incident));

        Path temporaryFile = Path.of(file + ".tmp");
        try (Writer writer = Files.newBufferedWriter(temporaryFile)) {
            data.store(writer, "Cybersecurity Incident Management System");
        }
        Files.move(temporaryFile, file, StandardCopyOption.REPLACE_EXISTING);
    }

    /** Loads everything from the file into the empty services, or throws if the file cannot be read. */
    public void load() throws IOException {
        Properties data = new Properties();
        try (Reader reader = Files.newBufferedReader(file)) {
            data.load(reader);
            restore(data);
        } catch (IllegalArgumentException | DateTimeException e) {
            throw new IOException("The file contains invalid data: " + e.getMessage(), e);
        }
    }

    /** Creates all objects first and stores them last, so that a bad value is found before anything is stored. */
    private void restore(Properties data) {
        Map<String, Analyst> analysts = new HashMap<>();
        Map<String, Reporter> reporters = new HashMap<>();
        Map<String, Asset> assets = new HashMap<>();
        List<Incident> incidents = new ArrayList<>();
        for (String id : readIds(data, "incidents")) {
            incidents.add(readIncident(data, id, analysts, reporters, assets));
        }
        List<Analyst> listedAnalysts = new ArrayList<>();
        for (String id : readIds(data, "analysts")) {
            listedAnalysts.add(analysts.computeIfAbsent(id, key -> readAnalyst(data, key)));
        }
        List<Reporter> listedReporters = new ArrayList<>();
        for (String id : readIds(data, "reporters")) {
            listedReporters.add(reporters.computeIfAbsent(id, key -> readReporter(data, key)));
        }
        List<Asset> listedAssets = new ArrayList<>();
        for (String id : readIds(data, "assets")) {
            listedAssets.add(assets.computeIfAbsent(id, key -> readAsset(data, key)));
        }
        int lastAnalyst = readNumber(data, "analysts.lastNumber");
        int lastReporter = readNumber(data, "reporters.lastNumber");
        int lastAsset = readNumber(data, "assets.lastNumber");
        int lastIncident = readNumber(data, "incidents.lastNumber");

        personService.restoreAnalysts(listedAnalysts, lastAnalyst);
        personService.restoreReporters(listedReporters, lastReporter);
        assetService.restoreAssets(listedAssets, lastAsset);
        incidentService.restoreIncidents(incidents, lastIncident);
    }

    private static void writeList(Properties data, String name, List<? extends Identifiable> items, int lastNumber) {
        data.setProperty(name, joinIds(items));
        data.setProperty(name + ".lastNumber", String.valueOf(lastNumber));
    }

    private static void writePerson(Properties data, Person person) {
        data.setProperty(person.getId() + ".name", person.getFullName());
        data.setProperty(person.getId() + ".email", person.getEmail());
        data.setProperty(person.getId() + ".detail", person.getDetail());
    }

    private static void writeAsset(Properties data, Asset asset) {
        data.setProperty(asset.getId() + ".type", asset.getClass().getSimpleName());
        data.setProperty(asset.getId() + ".name", asset.getName());
        data.setProperty(asset.getId() + ".ipAddress", asset.getIpAddress());
        data.setProperty(asset.getId() + ".detail", asset.getDetail());
    }

    /** Also writes the people and assets of the incident, because a closed incident may refer to deleted ones. */
    private static void writeIncident(Properties data, Incident incident) {
        String id = incident.getId();
        data.setProperty(id + ".title", incident.getTitle());
        data.setProperty(id + ".description", incident.getDescription());
        data.setProperty(id + ".severity", incident.getSeverity().name());
        data.setProperty(id + ".category", incident.getCategory().name());
        data.setProperty(id + ".status", incident.getStatus().name());
        data.setProperty(id + ".reportedAt", incident.getReportedAt().toString());
        data.setProperty(id + ".reporter", incident.getReportedBy().getId());
        writePerson(data, incident.getReportedBy());
        if (incident.isAssigned()) {
            data.setProperty(id + ".analyst", incident.getAssignedAnalyst().getId());
            writePerson(data, incident.getAssignedAnalyst());
        }
        data.setProperty(id + ".assets", joinIds(incident.getAffectedAssets()));
        incident.getAffectedAssets().forEach(asset -> writeAsset(data, asset));

        List<InvestigationLog> logs = incident.getLogs();
        data.setProperty(id + ".notes", String.valueOf(logs.size()));
        for (int i = 0; i < logs.size(); i++) {
            String note = id + ".note" + (i + 1);
            data.setProperty(note + ".time", logs.get(i).getTimestamp().toString());
            data.setProperty(note + ".author", logs.get(i).getAuthorName());
            data.setProperty(note + ".text", logs.get(i).getNote());
        }
    }

    private static Analyst readAnalyst(Properties data, String id) {
        return new Analyst(id, read(data, id + ".name"), read(data, id + ".email"), read(data, id + ".detail"));
    }

    private static Reporter readReporter(Properties data, String id) {
        return new Reporter(id, read(data, id + ".name"), read(data, id + ".email"), read(data, id + ".detail"));
    }

    private static Asset readAsset(Properties data, String id) {
        String type = read(data, id + ".type");
        String name = read(data, id + ".name");
        String ipAddress = read(data, id + ".ipAddress");
        String detail = read(data, id + ".detail");
        return switch (type) {
            case "Server" -> new Server(id, name, ipAddress, detail);
            case "Workstation" -> new Workstation(id, name, ipAddress, detail);
            case "NetworkDevice" -> new NetworkDevice(id, name, ipAddress, detail);
            default -> throw new IllegalArgumentException("Unknown asset type: " + type);
        };
    }

    /** Creates one incident. The maps make sure that the same id always gives the same object. */
    private static Incident readIncident(Properties data, String id, Map<String, Analyst> analysts,
                                         Map<String, Reporter> reporters, Map<String, Asset> assets) {
        Reporter reporter = reporters.computeIfAbsent(read(data, id + ".reporter"), key -> readReporter(data, key));
        Incident incident = new Incident(id, read(data, id + ".title"), read(data, id + ".description"),
                Severity.valueOf(read(data, id + ".severity")), IncidentCategory.valueOf(read(data, id + ".category")),
                reporter, LocalDateTime.parse(read(data, id + ".reportedAt")));
        if (data.containsKey(id + ".analyst")) {
            incident.assignTo(analysts.computeIfAbsent(read(data, id + ".analyst"), key -> readAnalyst(data, key)));
        }
        for (String assetId : readIds(data, id + ".assets")) {
            incident.addAffectedAsset(assets.computeIfAbsent(assetId, key -> readAsset(data, key)));
        }
        for (int i = 1; i <= readNumber(data, id + ".notes"); i++) {
            String note = id + ".note" + i;
            incident.addLog(LocalDateTime.parse(read(data, note + ".time")),
                    read(data, note + ".author"), read(data, note + ".text"));
        }

        // A new incident is OPEN, so it takes the normal steps of the workflow up to the saved status.
        // This must come last, because a closed incident cannot be changed any more.
        IncidentStatus savedStatus = IncidentStatus.valueOf(read(data, id + ".status"));
        for (int step = 1; step <= savedStatus.ordinal(); step++) {
            incident.changeStatus(IncidentStatus.values()[step]);
        }
        return incident;
    }

    private static String joinIds(List<? extends Identifiable> items) {
        return String.join(",", items.stream().map(Identifiable::getId).toList());
    }

    private static List<String> readIds(Properties data, String key) {
        String ids = read(data, key);
        return ids.isEmpty() ? List.of() : List.of(ids.split(","));
    }

    private static int readNumber(Properties data, String key) {
        return Integer.parseInt(read(data, key));
    }

    /** Returns the saved value, or throws if the file does not contain it. */
    private static String read(Properties data, String key) {
        String value = data.getProperty(key);
        if (value == null) {
            throw new IllegalArgumentException("Missing entry " + key);
        }
        return value;
    }
}

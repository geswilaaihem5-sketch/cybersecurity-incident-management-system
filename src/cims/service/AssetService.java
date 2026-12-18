package cims.service;

import cims.exceptions.EntityInUseException;
import cims.exceptions.EntityNotFoundException;
import cims.model.Asset;
import cims.model.NetworkDevice;
import cims.model.Server;
import cims.model.Workstation;
import cims.repository.Repository;
import cims.util.IdGenerator;

import java.util.List;

/** Registers and finds IT assets, and deletes them when that is safe. */
public class AssetService {
    private final Repository<Asset> assets;
    private final IncidentService incidentService;
    private final IdGenerator idGenerator = new IdGenerator("AS");

    public AssetService(Repository<Asset> assets, IncidentService incidentService) {
        this.assets = assets;
        this.incidentService = incidentService;
    }

    public Server registerServer(String name, String ipAddress, String operatingSystem) {
        Server server = new Server(idGenerator.nextId(), name, ipAddress, operatingSystem);
        assets.save(server);
        idGenerator.markUsed();
        return server;
    }

    public Workstation registerWorkstation(String name, String ipAddress, String assignedUser) {
        Workstation workstation = new Workstation(idGenerator.nextId(), name, ipAddress, assignedUser);
        assets.save(workstation);
        idGenerator.markUsed();
        return workstation;
    }

    public NetworkDevice registerNetworkDevice(String name, String ipAddress, String deviceType) {
        NetworkDevice device = new NetworkDevice(idGenerator.nextId(), name, ipAddress, deviceType);
        assets.save(device);
        idGenerator.markUsed();
        return device;
    }

    /** Returns the asset with this id, or throws if there is none. */
    public Asset getAsset(String id) {
        return assets.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Asset", id));
    }

    public List<Asset> getAllAssets() {
        return assets.findAll();
    }

    public int getLastAssetNumber() {
        return idGenerator.getLastNumber();
    }

    /** Puts saved assets back into the empty system. New ids continue after the given number. */
    public void restoreAssets(List<Asset> savedAssets, int lastNumber) {
        savedAssets.forEach(assets::save);
        idGenerator.continueAfter(lastNumber);
    }

    /** Deletes the asset, or throws if it is linked to incidents that are not closed. */
    public void deleteAsset(String id) {
        Asset asset = getAsset(id);
        int notClosed = IncidentService.countNotClosed(incidentService.getIncidentsAffecting(asset));
        if (notClosed > 0) {
            throw new EntityInUseException(asset.getName(), notClosed);
        }
        assets.deleteById(id);
    }
}

package cims.ui;

import cims.model.Asset;
import cims.service.AssetService;
import cims.service.IncidentService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;

/** Lists the IT assets and lets the user add, edit and delete them. */
public class AssetPanel extends JPanel {
    private final AssetService assetService;
    private final IncidentService incidentService;
    private final ReadOnlyTable table =
            new ReadOnlyTable("ID", "Name", "IP address", "Type", "Criticality", "Unresolved");

    /** The assets in the table, in the same order as its rows. */
    private List<Asset> shownAssets = List.of();

    public AssetPanel(AssetService assetService, IncidentService incidentService) {
        super(new BorderLayout(8, 8));
        this.assetService = assetService;
        this.incidentService = incidentService;

        table.getColumnModel().getColumn(3).setPreferredWidth(170);
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(createButtonBar(), BorderLayout.SOUTH);
        refresh();
    }

    public void refresh() {
        shownAssets = assetService.getAllAssets();
        table.clear();
        for (Asset asset : shownAssets) {
            table.addRow(asset.getId(), asset.getName(), asset.getIpAddress(),
                    asset.getTypeDescription(), asset.getCriticalityWeight(),
                    IncidentService.countUnresolved(incidentService.getIncidentsAffecting(asset)));
        }
    }

    private JPanel createButtonBar() {
        JButton serverButton = new JButton("Add server...");
        JButton workstationButton = new JButton("Add workstation...");
        JButton deviceButton = new JButton("Add network device...");
        JButton editButton = new JButton("Edit...");
        JButton deleteButton = new JButton("Delete...");
        serverButton.addActionListener(event -> addServer());
        workstationButton.addActionListener(event -> addWorkstation());
        deviceButton.addActionListener(event -> addNetworkDevice());
        editButton.addActionListener(event -> editAsset());
        deleteButton.addActionListener(event -> deleteAsset());
        table.enableWithSelection(editButton, deleteButton);

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        bar.add(serverButton);
        bar.add(workstationButton);
        bar.add(deviceButton);
        bar.add(editButton);
        bar.add(deleteButton);
        return bar;
    }

    private void addServer() {
        TextForm form = new TextForm("Name", "IP address", "Operating system");
        showAddDialog(form, "Add server", () ->
                assetService.registerServer(form.getText(0), form.getText(1), form.getText(2)));
    }

    private void addWorkstation() {
        TextForm form = new TextForm("Name", "IP address", "Assigned user");
        showAddDialog(form, "Add workstation", () ->
                assetService.registerWorkstation(form.getText(0), form.getText(1), form.getText(2)));
    }

    private void addNetworkDevice() {
        TextForm form = new TextForm("Name", "IP address", "Device type");
        showAddDialog(form, "Add network device", () ->
                assetService.registerNetworkDevice(form.getText(0), form.getText(1), form.getText(2)));
    }

    private void showAddDialog(TextForm form, String title, Runnable save) {
        if (FormDialog.show(this, form, title, save)) {
            refresh();
            table.selectRow(shownAssets.size() - 1);
        }
    }

    private void editAsset() {
        int row = table.getSelectedRow();
        Asset asset = shownAssets.get(row);
        TextForm form = new TextForm("Name", "IP address", asset.getDetailName());
        form.setTexts(asset.getName(), asset.getIpAddress(), asset.getDetail());
        if (FormDialog.show(this, form, "Edit " + asset.getId(), () ->
                asset.updateDetails(form.getText(0), form.getText(1), form.getText(2)))) {
            refresh();
            table.selectRow(row);
        }
    }

    private void deleteAsset() {
        Asset asset = shownAssets.get(table.getSelectedRow());
        if (DeleteDialog.show(this, DisplayText.withId(asset), () -> assetService.deleteAsset(asset.getId()))) {
            refresh();
        }
    }
}

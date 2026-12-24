package com.salumita.mikimup.ui;

import com.salumita.mikimup.api.ApiClient;
import com.salumita.mikimup.model.Cart;
import com.salumita.mikimup.model.Product;

import java.awt.*;
import java.text.NumberFormat;
import java.util.Locale;

import javax.swing.*;

public class MainFrame extends JFrame {

    private final ApiClient apiClient = new ApiClient();
    private final Cart cart = new Cart();

    private final DefaultListModel<String> cartListModel = new DefaultListModel<>();
    private final JLabel totalLabel = new JLabel("Total: Rp0");
    private final JList<String> cartList = new JList<>(cartListModel);

    // Constructor yang tadi hilang
    public MainFrame() {
        setTitle("Mikimup - Ordering System");
        setSize(850, 550);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        buildUI();
    }

    private void buildUI() {
        setLayout(new BorderLayout(12, 12));

        JLabel heading = new JLabel("MIKIMUP", SwingConstants.CENTER);
        heading.setFont(new Font("SansSerif", Font.BOLD, 28));
        add(heading, BorderLayout.NORTH);

        JPanel products = new JPanel(new GridLayout(0, 2, 10, 10));
        products.setBorder(BorderFactory.createTitledBorder("Daftar Produk"));

        for (Product product : loadProductsFromApi()) {
            JButton button = new JButton(
                    "<html><b>" + product.getName()
                    + "</b><br>Rp" + product.getPrice().toPlainString()
                    + "<br>Tambah ke keranjang</html>"
            );

            button.addActionListener(e -> {
                cart.addProduct(product);
                refreshCart();
            });

            products.add(button);
        }

        add(new JScrollPane(products), BorderLayout.CENTER);

        JPanel right = new JPanel(new BorderLayout(8, 8));
        right.setPreferredSize(new Dimension(270, 0));
        right.setBorder(BorderFactory.createTitledBorder("Keranjang"));
        right.add(new JScrollPane(cartList), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new GridLayout(0, 1, 5, 5));
        bottom.add(totalLabel);

        JButton cashButton = new JButton("Checkout - Tunai");
        cashButton.addActionListener(e -> checkout(true));

        JButton qrisButton = new JButton("Checkout - QRIS");
        qrisButton.addActionListener(e -> checkout(false));

        JButton clearButton = new JButton("Kosongkan Keranjang");
        clearButton.addActionListener(e -> {
            cart.clear();
            refreshCart();
        });

        bottom.add(cashButton);
        bottom.add(qrisButton);
        bottom.add(clearButton);

        right.add(bottom, BorderLayout.SOUTH);
        add(right, BorderLayout.EAST);
    }

    private void refreshCart() {
        cartListModel.clear();

        for (Cart.Item item : cart.getItems()) {
            cartListModel.addElement(
                    item.product().getName()
                    + " x" + item.quantity()
                    + " — Rp"
                    + item.product().getPrice()
                            .multiply(java.math.BigDecimal.valueOf(item.quantity()))
                            .toPlainString()
            );
        }

        totalLabel.setText(
                "Total: "
                + NumberFormat.getCurrencyInstance(new Locale("id", "ID"))
                        .format(cart.getTotal())
        );
    }

    private void checkout(boolean cash) {
        if (cart.getItems().isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Keranjang belanja masih kosong.",
                    "Checkout Gagal",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        String paymentMethod = cash ? "CASH" : "QRIS";

        StringBuilder itemsJson = new StringBuilder("[");
        int i = 0;
        for (Cart.Item item : cart.getItems()) {
            if (i > 0) {
                itemsJson.append(",");
            }
            itemsJson.append(String.format(
                    "{\"productId\": %d, \"quantity\": %d}",
                    item.product().getId(),
                    item.quantity()
            ));
            i++;
        }
        itemsJson.append("]");

        String jsonPayload = String.format(
                "{\"paymentMethod\": \"%s\", \"items\": %s}",
                paymentMethod,
                itemsJson.toString()
        );

        try {
            String response = apiClient.checkout(jsonPayload);

            JOptionPane.showMessageDialog(
                    this,
                    "Pesanan berhasil disimpan ke server!\n" + response,
                    "Checkout Sukses",
                    JOptionPane.INFORMATION_MESSAGE
            );

            cart.clear();
            refreshCart();

        } catch (Exception e) {
            JOptionPane.showMessageDialog(
                    this,
                    "Gagal terhubung ke Backend:\n" + e.getMessage(),
                    "Checkout Gagal",
                    JOptionPane.WARNING_MESSAGE
            );
        }
    }

    private java.util.List<Product> loadProductsFromApi() {
        java.util.List<Product> list = new java.util.ArrayList<>();
        try {
            String json = apiClient.getProductsJson();
            String content = json.trim();
            if (content.startsWith("[")) {
                content = content.substring(1);
            }
            if (content.endsWith("]")) {
                content = content.substring(0, content.length() - 1);
            }
            if (content.isBlank()) {
                return list;
            }

            String[] objects = content.split("\\},\\s*\\{");
            for (String obj : objects) {
                String clean = obj.replace("{", "").replace("}", "");
                int id = 0;
                String name = "";
                java.math.BigDecimal price = java.math.BigDecimal.ZERO;

                for (String pair : clean.split(",")) {
                    String[] kv = pair.split(":", 2);
                    if (kv.length < 2) {
                        continue;
                    }
                    String key = kv[0].replace("\"", "").trim();
                    String val = kv[1].replace("\"", "").trim();
                    if (key.equals("id")) {
                        id = Integer.parseInt(val);
                    } else if (key.equals("name")) {
                        name = val;
                    } else if (key.equals("price")) {
                        price = new java.math.BigDecimal(val);
                    }
                }
                if (id > 0) {
                    list.add(new Product(id, name, price));
                }
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(
                    this,
                    "Gagal memuat daftar produk dari Backend:\n" + e.getMessage(),
                    "Error Koneksi",
                    JOptionPane.ERROR_MESSAGE
            );
        }
        return list;
    }
}

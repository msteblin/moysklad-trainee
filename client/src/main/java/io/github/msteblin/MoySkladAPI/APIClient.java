package io.github.msteblin.MoySkladAPI;

public record APIClient(ProductAPI products) {
    public APIClient(String msToken) {
        Core core = new Core(msToken);
        this(new ProductAPI(core));
    }
}

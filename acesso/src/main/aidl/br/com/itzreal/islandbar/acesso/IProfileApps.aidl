package br.com.itzreal.islandbar.acesso;

interface IProfileApps {
    String catalog() = 1;
    String openApp(int profile, String component) = 2;
    void destroy() = 16777114;
}

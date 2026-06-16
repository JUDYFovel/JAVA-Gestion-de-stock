# Stock Management Project

## Architecture
- **Server**: REST API avec Servlets/JDBC (déployable dans Tomcat)
- **Client**: Application Swing consommant l'API REST

## Tables
1. **Produit** (numProduit, design, stock)
2. **BonEntree** (numBonEntree, numProduit, qteEntree, dateEntree)
3. **BonSortie** (numBonSortie, numProduit, qteSortie, dateSortie)

## Calcul Stock
`NouveauStock = AncienStock + qteEntree - qteSortie`

## Endpoints REST

### Produits
- GET `/api/produits` - Liste tous les produits
- GET `/api/produits/{id}` - Un produit
- GET `/api/produits/search?keyword=x` - Recherche
- POST `/api/produits` - Créer (JSON: numProduit, design, stock)
- PUT `/api/produits/{id}` - Modifier
- DELETE `/api/produits/{id}` - Supprimer

### BonEntree
- GET `/api/bonentrees` - Liste
- GET `/api/bonentrees/produit/{numProduit}` - Par produit
- POST `/api/bonentrees` - Créer

### BonSortie
- GET `/api/bonsorties` - Liste
- GET `/api/bonsorties/produit/{numProduit}` - Par produit
- POST `/api/bonsorties` - Créer

## Démarrage

### Serveur
1. Déployer le WAR dans Tomcat ou exécuter avec Jetty
2. Ou compiler manuellement:
```bash
cd stock-management
javac -cp "lib/*" -d build src/main/java/com/stock/**/*.java
```

### Client
```bash
cd stock-client
javac -cp ".:lib/*" *.java
java -cp ".:lib/*" StockClient
```

## Test
Exécuter `StockTest.java` pour valider les opérations CRUD et les calculs de stock.
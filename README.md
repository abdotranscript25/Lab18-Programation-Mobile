# 📱 Lab 18 – ViewModel et LiveData en Android

## 🎯 Objectif du laboratoire

Comprendre **pourquoi** et **comment** utiliser **ViewModel** et **LiveData** pour résoudre le problème de perte de données lors des changements de configuration (rotation d'écran, changement de thème, etc.) et construire une architecture **MVVM** robuste.

---

## 🧠 Le problème fondamental

### Que se passe-t-il lors d'une rotation d'écran ?

```
Lancement de l'application
        ↓
Activity créée (onCreate)
        │  Variable d'instance : count = 5
        ↓
Rotation de l'écran (changement de configuration)
        ↓
❌ L'ancienne Activity est DÉTRUITE (onDestroy)
        │  → Toutes les variables d'instance sont PERDUES !
        ↓
✅ Nouvelle Activity est CRÉÉE (onCreate)
        │  count = 0 (valeur par défaut)
        ↓
⚠️ L'utilisateur perd ses données !
```

---

## 📊 Comparaison des deux approches

### Partie 1 — Approche classique (sans ViewModel)

```java
public class MainActivity extends AppCompatActivity {
    private int count = 0; // ← Variable perdue à la rotation !

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putInt("compteur_key", count); // Sauvegarde MANUELLE
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        if (savedInstanceState != null) {
            count = savedInstanceState.getInt("compteur_key", 0); // Restauration MANUELLE
        }
    }
}
```

<img width="892" height="838" alt="Main1" src="https://github.com/user-attachments/assets/b4ef95e2-deee-4789-93b5-0cedac163e9e" />
<img width="893" height="838" alt="Main1_2" src="https://github.com/user-attachments/assets/782b746e-7dc4-4054-91c7-5d19861afbcf" />









| Caractéristique | Description |
|-----------------|-------------|
| Sauvegarde | Manuelle via `onSaveInstanceState()` |
| Restauration | Manuelle via `savedInstanceState` |
| Types supportés | Uniquement types primitifs (`int`, `String`, etc.) |
| Objets complexes | ❌ Impossible (`List`, `Date`, `Bitmap`, etc.) |
| Threads | ❌ Impossible |
| Code | Mélangé dans l'Activity |

### Partie 2 — Approche ViewModel + LiveData

```java
// ViewModel (survit aux rotations)
public class CounterViewModel extends ViewModel {
    private final MutableLiveData<Integer> countLiveData = new MutableLiveData<>();

    public void increment() {
        Integer current = countLiveData.getValue();
        countLiveData.setValue(current + 1); // Modification + notification auto
    }
}

// Activity (se reconnecte au ViewModel)
public class MainActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(CounterViewModel.class);
        viewModel.getCount().observe(this, newCount -> {
            tvCount.setText(String.valueOf(newCount)); // UI auto mise à jour
        });
    }
}
```

| Caractéristique | Description |
|-----------------|-------------|
| Sauvegarde | Automatique (ViewModel survit dans `ViewModelStore`) |
| Restauration | Automatique (reconnexion au même ViewModel) |
| Types supportés | N'importe quel objet (`List`, `Date`, etc.) |
| Threads | ✅ Possible avec `postValue()` |
| Code | Séparé (ViewModel = logique, Activity = UI) |

---

## 🔬 Pourquoi `onSaveInstanceState()` a ses limites

| Scénario | `onSaveInstanceState()` | ViewModel + LiveData |
|----------|------------------------|----------------------|
| `int`, `String`, `boolean` | ✅ Fonctionne | ✅ Fonctionne (mais plus simple) |
| `List<Note>` (100 notes) | ❌ Trop lourd (Bundle limité ~1 Mo) | ✅ Fonctionne |
| `Bitmap` (image) | ❌ Impossible (taille) | ✅ Fonctionne |
| Thread en arrière-plan | ❌ Impossible | ✅ Possible avec `postValue()` |
| Kill processus | ❌ Bundle perdu | ❌ ViewModel perdu (→ `SavedStateHandle`) |

---

## 🏗️ Architecture MVVM avec ViewModel + LiveData

```
┌──────────────────┐     ┌────────────────────┐     ┌─────────────────┐
│      VIEW        │     │     VIEWMODEL      │     │     MODEL       │
│  (MainActivity)  │────▶│ (CounterViewModel) │────▶│   (Données)     │
│                  │     │                    │     │                 │
│ • Affiche l'UI   │     │ • Logique métier   │     │ • Stockage      │
│ • Observe        │◄────│ • Stocke données   │     │   (Room, etc.)  │
│   LiveData       │     │   (LiveData)       │     │                 │
│ • Envoie actions │     │                    │     │                 │
└──────────────────┘     └────────────────────┘     └─────────────────┘

Flux : Action utilisateur → ViewModel → modification LiveData
       → Observer notifié → UI mise à jour automatiquement
```

---

## 🔄 Cycle de vie avec ViewModel

```
Activity créée (onCreate)
        │
        ├── new ViewModelProvider(this).get()
        │         │
        │         ├── ViewModel existe déjà ?
        │         │         ├── OUI → retourne l'existant ✅
        │         │         └── NON → crée un nouveau
        │         │
        └── LiveData.observe(this, observer)
                  └── Observer actif uniquement si Activity STARTED/RESUMED

Rotation d'écran
        │
        ├── onDestroy() de l'ancienne Activity
        │         └── BUT : ViewModel SURVIT (ViewModelStore) ✅
        │
        └── onCreate() de la nouvelle Activity
                  └── new ViewModelProvider(this).get()
                            └── retourne le MÊME ViewModel ✅
```

---

## 🧠 Concepts clés

### ViewModel

| Concept | Explication |
|---------|-------------|
| Rôle | Stocker et gérer les données liées à l'UI |
| Cycle de vie | Survit aux changements de configuration |
| Destruction | Détruit quand l'Activity est finie (`finish()`) ou le processus tué |
| `ViewModelStore` | Endroit où Android stocke les ViewModels |

```java
viewModel = new ViewModelProvider(this).get(CounterViewModel.class);
```

### LiveData

| Concept | Explication |
|---------|-------------|
| Rôle | Conteneur de données observable et lifecycle-aware |
| `MutableLiveData` | Version modifiable (utilisée DANS le ViewModel) |
| `LiveData` | Version lecture seule (exposée à l'Activity) |
| Observer | Interface qui réagit aux changements |

```java
// Exposition à l'Activity (lecture seule)
public LiveData<Integer> getCount() {
    return countLiveData;
}

// Observation (Lifecycle-aware)
viewModel.getCount().observe(this, newCount -> {
    tvCount.setText(String.valueOf(newCount));
});
```

### `MutableLiveData` vs `LiveData`

| Type | Où l'utiliser ? | Peut être modifié ? |
|------|-----------------|---------------------|
| `MutableLiveData<T>` | Dans le ViewModel | ✅ Oui (`setValue` / `postValue`) |
| `LiveData<T>` | Exposé à l'Activity | ❌ Non (lecture seule) |

### `setValue()` vs `postValue()`

| Méthode | Thread | Utilisation |
|---------|--------|-------------|
| `setValue()` | Thread principal uniquement | Modification depuis l'UI ou ViewModel |
| `postValue()` | N'importe quel thread | Modification depuis un thread background |

---

## 📱 Fonctionnalités de l'application

| Fonctionnalité | Partie 1 (sans ViewModel) | Partie 2 (avec ViewModel) |
|----------------|---------------------------|---------------------------|
| Incrémenter le compteur | ✅ | ✅ |
| Décrémenter le compteur | ✅ | ✅ |
| Réinitialiser le compteur | ✅ | ✅ |
| Survie à la rotation | ⚠️ Limitée (types simples) | ✅ Complète |
| Mise à jour UI auto | ❌ Manuelle | ✅ Automatique (LiveData) |
| Séparation des responsabilités | ❌ Tout dans l'Activity | ✅ MVVM |

---

## 💻 Extraits de code importants

### ViewModel — `CounterViewModel.java`

```java
public class CounterViewModel extends ViewModel {
    private final MutableLiveData<Integer> countLiveData = new MutableLiveData<>();

    public CounterViewModel() {
        countLiveData.setValue(0);
    }

    public void increment() {
        Integer current = countLiveData.getValue();
        if (current != null) countLiveData.setValue(current + 1);
    }

    public void decrement() {
        Integer current = countLiveData.getValue();
        if (current != null) countLiveData.setValue(current - 1);
    }

    public void reset() {
        countLiveData.setValue(0);
    }

    public LiveData<Integer> getCount() {
        return countLiveData; // Lecture seule pour l'Activity
    }
}
```

<img width="874" height="837" alt="CounterViewModel1" src="https://github.com/user-attachments/assets/a0785d26-2773-4c9d-8661-3a800e226c7c" />
<img width="816" height="497" alt="CounterViewModel2" src="https://github.com/user-attachments/assets/1a896775-18c7-4ea6-b8a8-8e200b896b2e" />








### Activity avec ViewModel — `MainActivity.java`

```java
public class MainActivity extends AppCompatActivity {
    private CounterViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 1. Récupération du ViewModel
        viewModel = new ViewModelProvider(this).get(CounterViewModel.class);

        // 2. Observation du LiveData
        viewModel.getCount().observe(this, newCount -> {
            tvCount.setText(String.valueOf(newCount));
        });

        // 3. Actions utilisateur
        btnIncrement.setOnClickListener(v -> viewModel.increment());
        btnDecrement.setOnClickListener(v -> viewModel.decrement());
        btnReset.setOnClickListener(v -> viewModel.reset());
    }
}
```

<img width="892" height="824" alt="Main2" src="https://github.com/user-attachments/assets/90386349-d8d0-4285-b914-eb88abe0616d" />
<img width="1034" height="321" alt="Main2_2" src="https://github.com/user-attachments/assets/803a4b3d-7b69-4bf0-8e2f-ffc8cdca64f3" />



---



## 🧪 Tests à effectuer

| Test | Action | Résultat attendu |
|------|--------|-----------------|
| 1 | Incrémenter 10 fois | Compteur = 10 |
| 2 | Rotation d'écran | Compteur = 10 (intact) |
| 3 | Changement de thème | Compteur = 10 (intact) |
| 4 | Décrémenter 3 fois | Compteur = 7 |
| 5 | Réinitialiser | Compteur = 0 |


**Approche Classique**
<img width="346" height="716" alt="Test1" src="https://github.com/user-attachments/assets/ca5ddf71-973f-4011-a01a-d9a90bbc321f" />


**ViewModel**
<img width="351" height="717" alt="Test2" src="https://github.com/user-attachments/assets/777346c4-9dd9-46e1-9a39-7765623526bd" />



## 🎬 Vidéo de démonstration

### Test 1 : Approche Classique



https://github.com/user-attachments/assets/f7c96268-c8a1-4fb3-8e50-4a1c17f76db4


### Test 2 : Avec ViewModel et LiveData



https://github.com/user-attachments/assets/b56285d2-30ba-4f38-8047-63a9a1c2596e



---


## 🐛 Résolution des erreurs courantes

| Erreur | Solution |
|--------|----------|
| `Cannot resolve symbol ViewModelProvider` | Vérifier dépendance `lifecycle-viewmodel` |
| `Cannot resolve symbol LiveData` | Vérifier dépendance `lifecycle-livedata` |
| Compteur se réinitialise après rotation | Vérifier que le ViewModel est récupéré avec `ViewModelProvider` |
| L'UI ne se met pas à jour | Vérifier l'appel à `.observe()` |

---

## 📚 RÉCAPITULATIF – CE QUE J'AI APPRIS

---

### ✅ Synthèse du laboratoire

Ce laboratoire m'a permis de comprendre le problème fondamental de la **perte de données lors des rotations d'écran**, et d'apprendre à le résoudre proprement avec **ViewModel** et **LiveData**. J'ai également compris les limites de `onSaveInstanceState()` pour les objets complexes, et pourquoi l'architecture **MVVM** améliore la maintenabilité du code.

---

### 📝 Les 6 points essentiels à retenir

| # | Point clé |
|---|-----------|
| 1 | **ViewModel** survit aux rotations car stocké dans le `ViewModelStore`, pas dans l'Activity |
| 2 | **`MutableLiveData`** dans le ViewModel, **`LiveData`** exposé à l'Activity (lecture seule) |
| 3 | **`setValue()`** sur le thread principal, **`postValue()`** depuis n'importe quel thread |
| 4 | **`onSaveInstanceState()`** est limité aux types primitifs et à ~1 Mo de données |
| 5 | L'Observer est **lifecycle-aware** : inactif si l'Activity est en arrière-plan |
| 6 | Pour survivre au **kill processus**, utiliser `SavedStateHandle` en plus du ViewModel |

---

### 📊 Récapitulatif des trois stratégies de persistance

| Stratégie | Survie rotation | Survie kill processus | Types supportés |
|-----------|-----------------|----------------------|-----------------|
| Variable d'instance | ❌ | ❌ | Tous |
| `onSaveInstanceState()` | ✅ | ✅ | Primitifs (~1 Mo) |
| ViewModel + LiveData | ✅ | ❌ | Tous (illimité) |
| ViewModel + `SavedStateHandle` | ✅ | ✅ | Tous (illimité) |

---

### 💡 Bonnes pratiques retenues

- [x] Ne jamais stocker de données persistantes directement dans l'Activity
- [x] Exposer `LiveData` (lecture seule) depuis le ViewModel, jamais `MutableLiveData`
- [x] Utiliser `postValue()` dès qu'on n'est pas sûr d'être sur le thread principal
- [x] Observer le LiveData avec `this` (Activity) pour que l'observation soit lifecycle-aware
- [x] Ne jamais faire référence à l'Activity ou au Context depuis le ViewModel

---

### 🎯 Compétences acquises

| Compétence | Niveau |
|------------|--------|
| Comprendre le cycle de vie Activity et la perte de données | ✅ Maîtrisé |
| Créer et utiliser un ViewModel | ✅ Maîtrisé |
| Utiliser MutableLiveData et observer depuis l'Activity | ✅ Maîtrisé |
| Distinguer `setValue()` et `postValue()` | ✅ Maîtrisé |
| Structurer une app selon l'architecture MVVM | ✅ Maîtrisé |
| Identifier les limites de `onSaveInstanceState()` | ✅ Maîtrisé |

---

### ✅ Vérification finale

- [x] Le compteur s'incrémente et se décrémente correctement
- [x] La rotation d'écran conserve la valeur
- [x] Le changement de thème conserve la valeur
- [x] L'UI se met à jour automatiquement (LiveData)
- [x] Le code respecte l'architecture MVVM

---

### 👨‍💻 Auteur

| Élément | Information |
|---------|-------------|
| **Nom** | El Hachimi Abdelhamid |
| **GitHub** | [abdotranscript25](https://github.com/abdotranscript25) |
| **Lab** | Programmation Mobile - Lab 18 |

---

### 📅 Version

| Élément | Information |
|---------|-------------|
| **Date** | Mai 2026 |
| **Version** | 1.0 |
| **Statut** | ✅ Finalisé |

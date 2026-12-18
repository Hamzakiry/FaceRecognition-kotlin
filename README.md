# Face Recognition Kotlin — version améliorée

Application Android pédagogique intégrant FaceSDK : import d’un visage, profils locaux et comparaison avec la caméra. Le moteur biométrique est fourni par le SDK tiers ; ce projet ne développe pas son propre modèle.

Cette version apporte une validation des seuils, une confirmation sur trois observations concordantes, des messages de décision explicites, une meilleure gestion de la caméra et des permissions, ainsi que le chiffrement des images et empreintes locales avec Android Keystore. Les résultats restent à évaluer sur un téléphone compatible avec des participants consentants.

Aucun chiffre de précision, résistance aux attaques ou temps de réponse global n’est revendiqué. L’activation valide du SDK est nécessaire. Les améliorations ont été publiées à la demande de l’auteur du projet.

## Ouvrir et compiler

Ouvrir ce dossier dans Android Studio. Utiliser Java 17 et Android SDK 35. Définir le chemin du SDK dans `local.properties` (fichier privé, ignoré par Git).

```powershell
./gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

APK de développement : `app/build/outputs/apk/debug/app-debug.apk`. Les bibliothèques natives livrées ciblent ARM ; la caméra et l’activation du SDK doivent être vérifiées sur appareil.

## Documentation

- [Améliorations, limites et protocole d’évaluation](docs/LOCAL_IMPROVEMENTS.md)
- [Modèle CSV vide pour des essais privés](docs/trials-template.csv)

```powershell
python -m unittest discover -s tools/tests -v
python tools/evaluate_scores.py private-trials/trials.csv --thresholds 0.6,0.7,0.8,0.9
```

Les essais unitaires utilisent des données techniques synthétiques. Ils ne constituent pas une mesure des performances de reconnaissance. Ne pas publier de données biométriques ni les essais individuels.

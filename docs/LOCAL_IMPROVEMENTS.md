# AmÃ©liorations locales - dÃ©cembre 2026

Le projet initial est une intÃ©gration Android/Kotlin de FaceSDK. Les traitements biomÃ©triques restent fournis par ce SDK ; son activation valide est nÃ©cessaire. Aucune clÃ© ni vÃ©rification de licence nâ€™a Ã©tÃ© remplacÃ©e ou contournÃ©e.

## Modifications
- Validation centralisÃ©e des seuils : valeurs finies de 0 Ã  1, valeur de repli si une prÃ©fÃ©rence existante est illisible. NaN et Infinity refusÃ©s.
- DÃ©cision explicite : aucun profil, aucun visage, plusieurs visages, prÃ©sence insuffisante, profil inconnu ou correspondance. Un seul visage et trois observations concordantes consÃ©cutives sont nÃ©cessaires avant lâ€™ouverture du rÃ©sultat. Ce filtre nâ€™est pas une preuve dâ€™amÃ©lioration de prÃ©cision.
- CamÃ©ra : dÃ©marrage uniquement quand lâ€™activitÃ© est active et la permission accordÃ©e, arrÃªt en pause, protection contre les traitements concurrents et les rÃ©sultats tardifs dâ€™une ancienne session. Message lors du refus de permission et accÃ¨s aux rÃ©glages Android.
- Import : sÃ©lection dâ€™un document image, dÃ©codage bornÃ© (cÃ´tÃ© long au plus 1600 pixels), correction EXIF, traitement SDK hors du thread principal et erreurs visibles.
- EnrÃ´lement : information et accord explicite, alias du profil, contrÃ´le des doublons, un seul visage. Un import de photo ne prouve pas la prÃ©sence rÃ©elle dâ€™une personne.
- Stockage : images recadrÃ©es et empreintes chiffrÃ©es en AES-GCM avec une clÃ© Android Keystore. Migration transactionnelle de la base version 1 vers 2 ; aucune suppression automatique de lâ€™ancienne base en cas dâ€™erreur. Les alias restent des mÃ©tadonnÃ©es lisibles. Aucune promesse de stockage matÃ©riel ni de certification.
- Sauvegardes : base exclue des rÃ¨gles cloud et transfert ; sauvegarde Android dÃ©sactivÃ©e.
- Suppression : confirmation avant une suppression ou une remise Ã  zÃ©ro. Liste actualisÃ©e aprÃ¨s succÃ¨s SQL, comparaison des noms par valeur, curseurs fermÃ©s.
- RÃ©sultat : scores arrondis, durÃ©e du traitement dâ€™une observation et rappel que la similaritÃ© nâ€™est pas une prÃ©cision mesurÃ©e.

## Ã‰valuation Ã  effectuer
Utiliser uniquement des participants consentants, des alias et un tÃ©lÃ©phone compatible. SÃ©parer les participants et conditions servant Ã  rÃ©gler les seuils de ceux de lâ€™Ã©valuation finale. Ã‰valuer Ã©clairage, pose, lunettes, refus camÃ©ra, photo sans visage, plusieurs visages et reprise aprÃ¨s pause.

Renseigner une copie privÃ©e de `trials-template.csv`, avec une ligne par essai et une vÃ©ritÃ© terrain indÃ©pendante (`same_person` = 1 ou 0). Ne pas publier les images, empreintes, profils ou essais individuels. La durÃ©e affichÃ©e mesure le traitement du frame, pas la latence complÃ¨te de capture ni le dÃ©lai nÃ©cessaire aux trois observations.

`python tools/evaluate_scores.py private-trials/trials.csv --thresholds 0.6,0.7,0.8,0.9`

Lâ€™outil calcule les taux de faux acceptÃ©s (FAR) et faux rejetÃ©s (FRR) pour les seuils donnÃ©s. Il ne mesure pas la rÃ©sistance Ã  toutes les attaques ni la logique temporelle des trois observations. Un type dâ€™essai absent donne un taux non calculable (null), jamais une prÃ©cision inventÃ©e. Aucun benchmark sur donnÃ©es rÃ©elles nâ€™est fourni.

## VÃ©rifications
`gradlew.bat :app:testDebugUnitTest :app:assembleDebug` avec Java 17 et Android SDK 35.
`python -m unittest discover -s tools/tests -v`

Le SDK natif embarquÃ© ne contient que des bibliothÃ¨ques ARM (arm64-v8a et armeabi-v7a). Un Ã©mulateur x86 ne valide pas la reconnaissance rÃ©elle. Les essais camÃ©ra/Keystore/migration sur appareil doivent Ãªtre rÃ©alisÃ©s sÃ©parÃ©ment avant de considÃ©rer cette version comme validÃ©e de bout en bout.

Aucun envoi sur GitHub ni changement du portfolio public nâ€™est prÃ©vu pour cette phase locale.

## Résultats locaux du 18 décembre 2026
- Compilation et génération de l’APK debug réussies (Java 17 / SDK 35).
- 4 tests de décision et stabilisation réussis ; le test d’exemple initial passe également.
- 3 tests Android de stockage réussis sur Pixel 9 Pro émulé / Android 16 : AES-GCM et altération, migration SQLite, doublon et conservation des données corrompues. Le test de contexte initial passe également.
- 3 tests Python de l’analyse des essais réussis.
- Écran de résultat défilant et typographie en sp pour les scores ; pas de validation visuelle sur téléphone physique à ce stade.
- Aucun essai biométrique réel, aucune mesure de FAR/FRR réelle.

## Essayer la version
Transférer l’APK debug sur un téléphone Android compatible ARM (Android 7 ou supérieur), puis l’ouvrir pour une installation de test. Si Android signale une signature incompatible avec une ancienne version, ne pas désinstaller avant d’avoir décidé du sort des profils existants : une désinstallation supprime les données locales. L’activation du SDK doit être valide pour utiliser la comparaison.

En cas d’erreur de stockage, ne pas effacer la base : le message est volontaire et la migration ne doit pas supprimer les profils pour masquer une erreur. Les données biométriques restent privées. Pour commencer les essais, utiliser uniquement son propre visage ou un participant consentant.

## Captures et contrôle du lancement
Le 18 décembre 2026, le lancement réel sur émulateur Android 16 a révélé que les constantes de FaceSDK déclenchent elles aussi l’initialisation native. Tous les accès au SDK au démarrage sont désormais inclus dans le bloc de gestion de LinkageError. Le message de compatibilité reste visible et les opérations faciales sont désactivées ; les réglages restent accessibles.

Un test Android supplémentaire vérifie l’ouverture de l’accueil et des réglages dans cet état et enregistre leurs captures réelles avec UiAutomation.takeScreenshot. Les cinq tests Android (dont le test de contexte initial) passent. Aucun résultat de reconnaissance n’a été simulé. Le SDK natif embarqué ne se charge pas sur cet émulateur Android 16 ; cela ne valide pas son fonctionnement sur téléphone physique.

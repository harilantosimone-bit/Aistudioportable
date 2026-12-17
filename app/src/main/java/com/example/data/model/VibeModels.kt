package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class VibeProject(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val framework: String = "HTML5 + CSS + JS",
    val htmlCode: String = "",
    val lastPrompt: String = "",
    val messageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class VibeMessage(
    @DocumentId val id: String = "",
    val role: String = ROLE_USER,
    val content: String = "",
    val codeApplied: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    companion object {
        const val ROLE_USER = "user"
        const val ROLE_ASSISTANT = "assistant"
    }
}

enum class ConsoleLevel {
    LOG,
    WARN,
    ERROR,
}

data class ConsoleEntry(
    val id: Long,
    val level: ConsoleLevel,
    val message: String,
    val lineNumber: Int,
)

data class StarterVibeIdea(
    val title: String,
    val tag: String,
    val prompt: String,
)

object StarterVibeCatalog {
    val quickIdeas = listOf(
        StarterVibeIdea(
            title = "Pomodoro Cyber",
            tag = "Productivité",
            prompt = "Crée un minuteur Pomodoro futuriste sombre avec anneau de progression SVG animé, boutons Démarrer/Pause/Reset, modes Focus 25m / Pause 5m et compteur de sessions.",
        ),
        StarterVibeIdea(
            title = "Calculatrice Néon",
            tag = "Utilitaire",
            prompt = "Crée une calculatrice scientifique élégante style verre fumé avec historique des calculs, boutons tactiles réactifs et support clavier.",
        ),
        StarterVibeIdea(
            title = "Snake Arcade",
            tag = "Jeu",
            prompt = "Crée un jeu Snake rétro néon sur Canvas HTML5 parfaitement jouable au tactile (D-Pad mobile + swipe), avec score, meilleur score localStorage et vitesse progressive.",
        ),
        StarterVibeIdea(
            title = "Budget Express",
            tag = "Finance",
            prompt = "Crée une mini app mobile de suivi de budget quotidien avec ajout de dépenses par catégorie, graphique en barres CSS/SVG et solde restant en temps réel.",
        ),
    )

    val defaultStarterHtml = """
<!DOCTYPE html>
<html lang="fr">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Vibe Starter</title>
  <style>
    * { box-sizing: border-box; margin: 0; padding: 0; }
    body {
      min-height: 100vh;
      display: flex;
      align-items: center;
      justify-content: center;
      background: radial-gradient(circle at top, #16233b 0%, #090c12 70%);
      color: #f1f5f9;
      font-family: system-ui, -apple-system, sans-serif;
      padding: 24px;
    }
    .card {
      width: 100%;
      max-width: 360px;
      background: rgba(19, 25, 38, 0.86);
      border: 1px solid rgba(34, 211, 238, 0.25);
      border-radius: 24px;
      padding: 28px;
      text-align: center;
      box-shadow: 0 20px 50px rgba(0, 0, 0, 0.45);
    }
    .badge {
      display: inline-block;
      padding: 6px 12px;
      border-radius: 999px;
      background: rgba(34, 211, 238, 0.14);
      color: #22d3ee;
      font-size: 12px;
      font-weight: 600;
      margin-bottom: 16px;
    }
    h1 { font-size: 22px; margin-bottom: 10px; }
    p { color: #94a3b8; font-size: 14px; line-height: 1.5; }
  </style>
</head>
<body>
  <div class="card">
    <span class="badge">Vibe Studio Prêt</span>
    <h1>Votre espace portable</h1>
    <p>Décrivez une application dans l'onglet Vibe IA pour la générer et la tester ici en direct.</p>
  </div>
</body>
</html>
    """.trimIndent()
}

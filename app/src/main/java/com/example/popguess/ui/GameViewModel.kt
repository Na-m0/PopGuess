import android.os.CountDownTimer
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.example.popguess.data.allWords
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.flow.update
import com.example.popguess.data.SCORE_INCREASE
import com.example.popguess.data.MAX_NO_OF_WORDS
import com.example.popguess.data.Word

class GameViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()
    private lateinit var currentWord: Word
    private var usedWords: MutableSet<String> = mutableSetOf()
    var currentScrambleImage: Int = 1
    var isImageVisible by mutableStateOf(false)
    private var countDownTimer: CountDownTimer? = null
    var timeLeft by mutableIntStateOf(10)


    init {
        startCountDownTimer()
    }
    // mettre un chrono a 10sec
    private fun startCountDownTimer() {
        countDownTimer = object : CountDownTimer(10000, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                timeLeft--
            }
            override fun onFinish() {
                skipWord()
            }
        }.start()
    }

    fun stopCountDownTimer() {
        countDownTimer?.cancel()
    }


    // Choisir un mot
    private fun pickRandomWordAndShuffle(): Word {
        // Continuer de choisir un nouveau mot au hasard jusqu'à obtenir un mot qui n'a pas été
        // utilisé
        currentWord = allWords.random()
        currentScrambleImage = currentWord.imageResourceId
        if (usedWords.contains(currentWord.text)) {
            return pickRandomWordAndShuffle()
        } else {
            usedWords.add(currentWord.text)
            return shuffleCurrentWord(currentWord)
        }
    }

    private fun shuffleCurrentWord(word: Word): Word {
        val shuffledText = word.text.toCharArray().apply { shuffle() }.joinToString("")
        return word.copy(text = shuffledText)
    }


    // Reset
    fun resetGame() {
        usedWords.clear()
        _uiState.value = GameUiState(currentScrambledWord = pickRandomWordAndShuffle().text)
        stopCountDownTimer()
        timeLeft = 10
        startCountDownTimer()
    }

    init {
        resetGame()
    }

    // Remettre le champ vide
    var userGuess by mutableStateOf("")
        private set

    fun updateUserGuess(guessedWord: String) {
        userGuess = guessedWord
    }

    // Verifier la reponse
    fun checkUserGuess() {
        if (userGuess.equals(currentWord.text, ignoreCase = true)) {
            // La proposition de l'utilisateur est correcte, augmenter le score
            // et appeler updateGameState() pour préparer le jeu pour le prochain tour
            val updateScore = _uiState.value.score.plus(SCORE_INCREASE)
            updateGameState(updateScore)
        } else {
            // La proposition de l'utilisateur est incorrecte, affiche une erreur
            _uiState.update { currentState ->
                currentState.copy(isGuessedWordWrong = true)
            }
        }
        // Réinitialiser la proposition de l'utilisateur
        updateUserGuess("")
    }


    // Mettre a jour le mot si juste et non si faux
    private fun updateGameState(updateScore: Int) {
        val adjustedScore = if (isImageVisible) {
            updateScore - 10
        } else {
            updateScore
        }
        if (usedWords.size == MAX_NO_OF_WORDS) {
            // Dernier tour dans le jeu, mettre à jour isGameOver à true, ne pas choisir un nouveau mot
            _uiState.update { currentState ->
                currentState.copy(
                    isGuessedWordWrong = false,
                    score = adjustedScore,
                    isGameOver = true
                )
            }
        } else {
            // Tour normal dans le jeu
            _uiState.update { currentState ->
                currentState.copy(
                    isGuessedWordWrong = false,
                    currentScrambledWord = pickRandomWordAndShuffle().text,
                    score = adjustedScore,
                    currentWordCount = currentState.currentWordCount.inc(),
                )
            }
        }
        stopCountDownTimer()
        timeLeft = 10
        startCountDownTimer()
        isImageVisible = false
    }

    // Passer un mot
    fun skipWord() {
        stopCountDownTimer()
        timeLeft = 10
        startCountDownTimer()
        updateGameState(_uiState.value.score)
        updateUserGuess("")
        isImageVisible = false
    }

    // Afficher l'image
    fun showImage() {
        isImageVisible = true
    }

}

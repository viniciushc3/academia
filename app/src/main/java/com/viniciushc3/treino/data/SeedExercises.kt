package com.viniciushc3.treino.data

object Muscles {
    val all = listOf(
        "Peito", "Costas", "Ombros", "Bíceps", "Tríceps", "Antebraço",
        "Quadríceps", "Posterior", "Glúteos", "Panturrilha", "Abdômen", "Corpo inteiro",
    )
}

object Equipments {
    val all = listOf("Barra", "Halteres", "Máquina", "Polia", "Smith", "Peso corporal", "Kettlebell", "Elástico", "Outro")
}

object SeedExercises {
    private fun e(name: String, muscle: String, equipment: String, instructions: String, rest: Int = 90) =
        Exercise(name = name, muscle = muscle, equipment = equipment, instructions = instructions, restSeconds = rest)

    val list = listOf(
        // Peito
        e("Supino reto com barra", "Peito", "Barra", "Deitado no banco, desça a barra até o meio do peito e empurre até estender os braços. Escápulas presas no banco.", 120),
        e("Supino inclinado com barra", "Peito", "Barra", "Banco a 30–45°. Desça a barra até a parte alta do peito e empurre.", 120),
        e("Supino declinado com barra", "Peito", "Barra", "Banco declinado. Desça a barra até a parte baixa do peito e empurre."),
        e("Supino reto com halteres", "Peito", "Halteres", "Desça os halteres ao lado do peito, cotovelos a cerca de 45° do tronco, e empurre."),
        e("Supino inclinado com halteres", "Peito", "Halteres", "Banco a 30–45°. Desça os halteres até a linha do peito e empurre juntando-os em cima."),
        e("Crucifixo com halteres", "Peito", "Halteres", "Braços quase estendidos, abra até sentir alongar o peito e feche em arco.", 60),
        e("Crucifixo na máquina (peck deck)", "Peito", "Máquina", "Feche os braços à frente do peito sem bater as alças e volte devagar.", 60),
        e("Crossover na polia", "Peito", "Polia", "Polias altas, puxe as alças em arco até se encontrarem à frente do quadril.", 60),
        e("Supino na máquina", "Peito", "Máquina", "Empurre as alças até estender os braços, sem travar os cotovelos."),
        e("Flexão de braço", "Peito", "Peso corporal", "Corpo reto, desça o peito até perto do chão e empurre.", 60),
        e("Paralelas (mergulho)", "Peito", "Peso corporal", "Incline o tronco à frente, desça até os ombros ficarem na linha dos cotovelos e suba."),
        // Costas
        e("Puxada frontal na polia", "Costas", "Polia", "Puxe a barra até a parte alta do peito, levando os cotovelos para baixo e para trás."),
        e("Puxada com triângulo", "Costas", "Polia", "Pegada neutra fechada, puxe até o peito mantendo o tronco levemente inclinado."),
        e("Barra fixa", "Costas", "Peso corporal", "Pegada pronada, suba até o queixo passar da barra e desça controlando.", 120),
        e("Remada curvada com barra", "Costas", "Barra", "Tronco inclinado, coluna neutra, puxe a barra até o abdômen.", 120),
        e("Remada unilateral com halter (serrote)", "Costas", "Halteres", "Apoie joelho e mão no banco e puxe o halter até o quadril."),
        e("Remada baixa na polia", "Costas", "Polia", "Sentado, puxe o triângulo até o abdômen, juntando as escápulas."),
        e("Remada na máquina", "Costas", "Máquina", "Peito apoiado, puxe as alças levando os cotovelos para trás."),
        e("Remada cavalinho (T-bar)", "Costas", "Barra", "Tronco inclinado, puxe a barra em T até o peito."),
        e("Pulldown com braços estendidos", "Costas", "Polia", "Braços quase retos, leve a barra da altura da cabeça até as coxas.", 60),
        e("Levantamento terra", "Costas", "Barra", "Barra junto às canelas, coluna neutra, levante estendendo quadril e joelhos juntos.", 180),
        e("Hiperextensão lombar", "Costas", "Peso corporal", "No banco romano, desça o tronco e suba até alinhar com as pernas.", 60),
        // Ombros
        e("Desenvolvimento com halteres", "Ombros", "Halteres", "Sentado, empurre os halteres da altura das orelhas até acima da cabeça."),
        e("Desenvolvimento militar com barra", "Ombros", "Barra", "Em pé, empurre a barra da clavícula até acima da cabeça, abdômen firme.", 120),
        e("Desenvolvimento na máquina", "Ombros", "Máquina", "Empurre as alças para cima sem travar os cotovelos."),
        e("Elevação lateral com halteres", "Ombros", "Halteres", "Eleve os halteres ao lado do corpo até a linha dos ombros, cotovelos levemente flexionados.", 60),
        e("Elevação lateral na polia", "Ombros", "Polia", "Polia baixa, eleve o braço lateralmente até a altura do ombro.", 60),
        e("Elevação frontal", "Ombros", "Halteres", "Eleve os halteres à frente até a altura dos ombros.", 60),
        e("Crucifixo inverso", "Ombros", "Halteres", "Tronco inclinado, abra os braços para os lados trabalhando o deltoide posterior.", 60),
        e("Face pull", "Ombros", "Polia", "Corda na altura do rosto, puxe abrindo as mãos ao lado das orelhas.", 60),
        e("Encolhimento com halteres", "Ombros", "Halteres", "Eleve os ombros em direção às orelhas e desça devagar.", 60),
        // Bíceps
        e("Rosca direta com barra", "Bíceps", "Barra", "Cotovelos colados ao corpo, flexione até a barra chegar perto dos ombros.", 60),
        e("Rosca alternada com halteres", "Bíceps", "Halteres", "Flexione um braço de cada vez, girando o punho para cima.", 60),
        e("Rosca martelo", "Bíceps", "Halteres", "Pegada neutra, flexione os cotovelos mantendo-os fixos.", 60),
        e("Rosca Scott", "Bíceps", "Máquina", "Braços apoiados no banco Scott, flexione sem tirar os cotovelos do apoio.", 60),
        e("Rosca na polia", "Bíceps", "Polia", "Polia baixa, flexione os cotovelos mantendo-os junto ao corpo.", 60),
        e("Rosca concentrada", "Bíceps", "Halteres", "Sentado, cotovelo apoiado na coxa, flexione o halter.", 60),
        // Tríceps
        e("Tríceps na polia (barra)", "Tríceps", "Polia", "Cotovelos fixos ao lado do corpo, estenda os braços para baixo.", 60),
        e("Tríceps corda", "Tríceps", "Polia", "Estenda os braços e abra a corda no final do movimento.", 60),
        e("Tríceps testa", "Tríceps", "Barra", "Deitado, desça a barra até a testa flexionando só os cotovelos e estenda.", 60),
        e("Tríceps francês", "Tríceps", "Halteres", "Halter atrás da cabeça, estenda os braços para cima.", 60),
        e("Mergulho no banco", "Tríceps", "Peso corporal", "Mãos no banco atrás do corpo, desça flexionando os cotovelos e suba.", 60),
        e("Supino fechado", "Tríceps", "Barra", "Pegada na largura dos ombros, cotovelos junto ao corpo."),
        // Antebraço
        e("Rosca de punho", "Antebraço", "Barra", "Antebraços apoiados, flexione os punhos para cima.", 45),
        e("Caminhada do fazendeiro", "Antebraço", "Halteres", "Segure halteres pesados e caminhe com postura ereta.", 90),
        // Quadríceps
        e("Agachamento livre", "Quadríceps", "Barra", "Barra nas costas, desça até as coxas ficarem paralelas ao chão ou abaixo, joelhos na direção dos pés.", 180),
        e("Agachamento no Smith", "Quadríceps", "Smith", "Pés levemente à frente, desça até as coxas ficarem paralelas ao chão.", 120),
        e("Agachamento frontal", "Quadríceps", "Barra", "Barra apoiada à frente dos ombros, tronco ereto, desça e suba.", 150),
        e("Agachamento goblet", "Quadríceps", "Halteres", "Halter junto ao peito, desça entre os joelhos e suba.", 90),
        e("Leg press 45°", "Quadríceps", "Máquina", "Pés na largura do quadril, desça até ~90° nos joelhos e empurre sem travar.", 120),
        e("Cadeira extensora", "Quadríceps", "Máquina", "Estenda os joelhos até quase retos e desça devagar.", 60),
        e("Hack machine", "Quadríceps", "Máquina", "Costas apoiadas, desça flexionando os joelhos e empurre.", 120),
        e("Afundo com halteres", "Quadríceps", "Halteres", "Dê um passo à frente e desça até o joelho de trás quase tocar o chão."),
        e("Agachamento búlgaro", "Quadríceps", "Halteres", "Pé de trás apoiado no banco, desça com a perna da frente."),
        e("Passada (avanço caminhando)", "Quadríceps", "Halteres", "Avance alternando as pernas, descendo o joelho de trás até perto do chão."),
        // Posterior
        e("Mesa flexora", "Posterior", "Máquina", "Deitado de bruços, flexione os joelhos trazendo o rolo aos glúteos.", 60),
        e("Cadeira flexora", "Posterior", "Máquina", "Sentado, flexione os joelhos empurrando o rolo para baixo.", 60),
        e("Stiff com barra", "Posterior", "Barra", "Joelhos levemente flexionados, desça a barra rente às pernas inclinando o quadril.", 120),
        e("Levantamento terra romeno", "Posterior", "Barra", "Leve o quadril para trás com a coluna neutra até sentir o posterior alongar.", 120),
        e("Flexora em pé", "Posterior", "Máquina", "Uma perna por vez, flexione o joelho levando o calcanhar ao glúteo.", 60),
        // Glúteos
        e("Elevação pélvica (hip thrust)", "Glúteos", "Barra", "Costas no banco, barra no quadril, eleve o quadril até alinhar com o tronco.", 120),
        e("Cadeira abdutora", "Glúteos", "Máquina", "Sentado, abra as pernas contra a resistência.", 60),
        e("Cadeira adutora", "Glúteos", "Máquina", "Sentado, feche as pernas contra a resistência.", 60),
        e("Coice na polia", "Glúteos", "Polia", "Tornozeleira na polia baixa, estenda o quadril levando a perna para trás.", 60),
        e("Glúteo na máquina (4 apoios)", "Glúteos", "Máquina", "Empurre a plataforma para trás estendendo o quadril.", 60),
        // Panturrilha
        e("Panturrilha em pé", "Panturrilha", "Máquina", "Suba na ponta dos pés o mais alto possível e desça alongando.", 60),
        e("Panturrilha sentado", "Panturrilha", "Máquina", "Sentado, eleve os calcanhares e desça devagar.", 60),
        e("Panturrilha no leg press", "Panturrilha", "Máquina", "Pontas dos pés na plataforma, empurre estendendo os tornozelos.", 60),
        // Abdômen
        e("Abdominal supra", "Abdômen", "Peso corporal", "Deitado, eleve os ombros do chão contraindo o abdômen.", 45),
        e("Abdominal infra", "Abdômen", "Peso corporal", "Deitado, eleve as pernas e o quadril em direção ao peito.", 45),
        e("Prancha", "Abdômen", "Peso corporal", "Apoie antebraços e pontas dos pés, corpo reto. Anote os segundos nas repetições.", 45),
        e("Prancha lateral", "Abdômen", "Peso corporal", "Apoio em um antebraço, corpo alinhado de lado. Anote os segundos nas repetições.", 45),
        e("Abdominal na polia", "Abdômen", "Polia", "Ajoelhado, puxe a corda flexionando o tronco.", 45),
        e("Elevação de pernas na barra", "Abdômen", "Peso corporal", "Pendurado, eleve as pernas até a altura do quadril ou mais.", 60),
        e("Abdominal bicicleta", "Abdômen", "Peso corporal", "Alterne cotovelo e joelho opostos em movimento de pedalar.", 45),
        e("Roda abdominal", "Abdômen", "Outro", "Ajoelhado, role à frente mantendo o abdômen firme e volte.", 60),
        // Corpo inteiro
        e("Kettlebell swing", "Corpo inteiro", "Kettlebell", "Leve o quadril para trás e projete-o à frente balançando o kettlebell até a altura do peito.", 60),
        e("Burpee", "Corpo inteiro", "Peso corporal", "Agache, leve as pernas para trás, faça uma flexão, volte e salte.", 60),
        e("Arremesso (thruster)", "Corpo inteiro", "Barra", "Agachamento frontal seguido de desenvolvimento em um movimento só.", 120),
    )
}

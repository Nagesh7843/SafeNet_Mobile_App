package com.safenet.android.core.quotes

data class DailyQuote(
    val number: Int,
    val category: String,
    val quote: String,
    val lesson: String
)

object DailyQuotesRepository {

    fun getQuoteForEpochDay(epochDay: Long): DailyQuote {
        val count = allQuotes.size
        val index = (((epochDay % count) + count) % count).toInt()
        return allQuotes[index]
    }

    fun getQuoteByNumber(number: Int): DailyQuote {
        val index = (number - 1).coerceIn(0, allQuotes.lastIndex)
        return allQuotes[index]
    }

    val allQuotes: List<DailyQuote> = listOf(
        // 1. Awareness – Understand the trap
        DailyQuote(
            number = 1,
            category = "Awareness",
            quote = "What you repeatedly consume eventually shapes what you become.",
            lesson = "Your habits influence your thoughts, expectations, and behaviour. Pornography can become a repeated escape from boredom, stress, or loneliness. Recognise the pattern instead of pretending it has no effect. Change begins when you understand what triggers you and why you keep returning to it."
        ),
        DailyQuote(
            number = 2,
            category = "Awareness",
            quote = "A moment of pleasure should never control a lifetime of potential.",
            lesson = "Short-term pleasure is not automatically wrong, but losing control over it can cost you valuable time. Your education, relationships, health, and ambitions deserve attention. Learn to distinguish between something you choose and something you feel compelled to do."
        ),
        DailyQuote(
            number = 3,
            category = "Awareness",
            quote = "The first victory is admitting that a habit has become a problem.",
            lesson = "Denial protects unhealthy patterns. Honesty exposes them. If pornography is affecting your concentration, sleep, relationships, or responsibilities, stop making excuses. Acknowledge the damage without hating yourself. You cannot solve a problem that you refuse to recognise."
        ),
        DailyQuote(
            number = 4,
            category = "Awareness",
            quote = "Your screen should be a tool, not a doorway to distraction.",
            lesson = "Technology is neutral, but your usage patterns matter. Endless private browsing, suggestive recommendations, and late-night scrolling can create opportunities for unwanted habits. Build boundaries around your devices. Make your digital environment support your goals rather than constantly challenge your self-control."
        ),
        DailyQuote(
            number = 5,
            category = "Awareness",
            quote = "A trigger recognised is a temptation better understood.",
            lesson = "Notice when urges appear. Is it loneliness, stress, boredom, frustration, or being alone with your phone? Identifying patterns helps you respond intelligently. Instead of fighting blindly, change the circumstances that repeatedly lead you towards the behaviour you want to leave behind."
        ),
        DailyQuote(
            number = 6,
            category = "Awareness",
            quote = "You cannot change yesterday, but you can interrupt today's pattern.",
            lesson = "Regretting previous behaviour does not automatically produce progress. Focus on the next decision. Close the website, leave the room, start a task, or contact someone. Small interruptions weaken automatic routines and give you an opportunity to make a different choice."
        ),
        DailyQuote(
            number = 7,
            category = "Awareness",
            quote = "Freedom begins when you stop negotiating with every urge.",
            lesson = "An urge does not require immediate action. You can notice it without obeying it. Practise delaying your response and moving towards another activity. The goal is not to eliminate every sexual thought; it is to develop the ability to make deliberate choices."
        ),
        DailyQuote(
            number = 8,
            category = "Awareness",
            quote = "Your private habits still influence your public future.",
            lesson = "What happens privately can affect your energy, confidence, time management, and relationships. Do not assume that hidden habits have no consequences. Build a life where your private choices support the person you want to become, rather than contradicting your stated ambitions."
        ),
        DailyQuote(
            number = 9,
            category = "Awareness",
            quote = "Awareness turns automatic behaviour into a conscious decision.",
            lesson = "Many habits happen because the brain learns familiar patterns. When you recognise the moment a routine begins, you create room to interrupt it. Pay attention to your environment, emotions, and device usage. Awareness is the starting point for intentional behaviour."
        ),
        DailyQuote(
            number = 10,
            category = "Awareness",
            quote = "Stop asking whether you can get away with it; ask whether it helps you.",
            lesson = "Hiding a behaviour does not make it beneficial. Evaluate your habits by their actual effects on your life. Does the behaviour support your responsibilities and values? If not, take practical steps to reduce it. Accountability is more useful than secrecy."
        ),

        // 2. Self-control – Master your decisions
        DailyQuote(
            number = 11,
            category = "Self-control",
            quote = "An urge is a feeling, not an instruction.",
            lesson = "Feelings can be intense without being commands. You do not have to act whenever an urge appears. Take a breath, change your surroundings, and allow the feeling to pass. Practising this distinction gradually strengthens your ability to respond rather than react."
        ),
        DailyQuote(
            number = 12,
            category = "Self-control",
            quote = "Discipline is choosing your future over a temporary impulse.",
            lesson = "Discipline is not about becoming emotionless. It means recognising what matters and acting accordingly, even when another option feels easier. Each time you choose a meaningful activity instead of an unwanted habit, you practise the skill of directing your behaviour."
        ),
        DailyQuote(
            number = 13,
            category = "Self-control",
            quote = "You do not need to win forever; you need to win the next decision.",
            lesson = "Thinking about lifelong abstinence can feel overwhelming. Narrow your attention to the present moment. Make one healthy decision, then repeat it tomorrow. Sustainable change is built through manageable actions, not dramatic promises that you cannot consistently maintain."
        ),
        DailyQuote(
            number = 14,
            category = "Self-control",
            quote = "Self-control grows through practice, not promises.",
            lesson = "Saying that you will change is easy. Changing your daily environment and routines requires effort. Establish specific boundaries, remove easy access to triggers, and develop replacement activities. Measure your progress through repeated actions instead of relying on motivation."
        ),
        DailyQuote(
            number = 15,
            category = "Self-control",
            quote = "Never let a passing urge make a permanent decision.",
            lesson = "Strong urges can temporarily narrow your attention. Avoid making impulsive choices when emotions are intense. Step away from your device, walk outside, or complete a simple task. Give yourself time to regain perspective before deciding how to act."
        ),
        DailyQuote(
            number = 16,
            category = "Self-control",
            quote = "Your attention is valuable; stop giving it away without thinking.",
            lesson = "Every minute spent online is a choice about where your attention goes. Uncontrolled browsing can consume time that could support your learning, fitness, or relationships. Use screen limits and purposeful schedules to protect the attention you need for important goals."
        ),
        DailyQuote(
            number = 17,
            category = "Self-control",
            quote = "The strongest boundary is the one you actually follow.",
            lesson = "Setting restrictions means little if you repeatedly ignore them. Choose realistic rules and make them difficult to bypass. Keep your phone outside your bedroom, use website blockers, and establish screen-free periods. Consistency matters more than creating an impressive list of rules."
        ),
        DailyQuote(
            number = 18,
            category = "Self-control",
            quote = "Do not confuse resisting temptation with punishing yourself.",
            lesson = "Self-control should come from respect for your goals, not hatred towards your body. Sexual thoughts and feelings are normal. Your responsibility is to choose healthy behaviour. Replace shame-based thinking with practical boundaries, emotional awareness, and consistent personal responsibility."
        ),
        DailyQuote(
            number = 19,
            category = "Self-control",
            quote = "You become stronger by practising the response you want to repeat.",
            lesson = "Every time you encounter a trigger, practise a healthier response. Go for a walk, exercise, study, or speak to someone. Repeated alternatives make healthier routines easier to access. Do not wait for perfect circumstances before practising better decisions."
        ),
        DailyQuote(
            number = 20,
            category = "Self-control",
            quote = "Control your choices before your choices control your routine.",
            lesson = "Habits become powerful through repetition. If you repeatedly respond to boredom with pornography, that connection may become automatic. Introduce different responses early. Keep a list of useful activities nearby and practise choosing them whenever the familiar trigger appears."
        ),

        // 3. Time and ambition – Protect your future
        DailyQuote(
            number = 21,
            category = "Time & Ambition",
            quote = "Your dreams deserve more attention than your distractions.",
            lesson = "Every important ambition requires time and concentration. If unwanted browsing repeatedly interrupts your work, create protected periods for studying and personal development. Put your phone away and work towards specific outcomes. Your future improves through the hours you invest consistently."
        ),
        DailyQuote(
            number = 22,
            category = "Time & Ambition",
            quote = "Do not sacrifice tomorrow's progress for tonight's impulse.",
            lesson = "Late-night browsing can interfere with sleep and leave you less prepared for the next day. Establish a fixed bedtime and stop using your phone before sleeping. Protecting your rest is part of protecting your concentration, health, and ability to perform."
        ),
        DailyQuote(
            number = 23,
            category = "Time & Ambition",
            quote = "A focused hour is worth more than a distracted evening.",
            lesson = "Productivity is not measured by how long you sit with a book or laptop. It depends on meaningful attention. Remove distracting websites, silence notifications, and work in focused sessions. Make your study time intentional instead of allowing interruptions to dictate your schedule."
        ),
        DailyQuote(
            number = 24,
            category = "Time & Ambition",
            quote = "Build a life that gives you reasons to leave the screen.",
            lesson = "Empty time can make unwanted habits more tempting. Develop interests beyond your phone: sports, fitness, friendships, reading, and meaningful projects. A fulfilling routine does not guarantee that urges disappear, but it gives you healthier ways to spend your time."
        ),
        DailyQuote(
            number = 25,
            category = "Time & Ambition",
            quote = "Your future is built in the hours nobody is watching.",
            lesson = "Real progress often happens without public recognition. The way you spend your private time influences your skills, habits, and responsibilities. Use those hours intentionally. Study, exercise, rest, and practise self-control even when nobody is checking your progress."
        ),
        DailyQuote(
            number = 26,
            category = "Time & Ambition",
            quote = "Do not let a browser decide the direction of your life.",
            lesson = "Algorithms are designed to keep people engaged, not to protect your personal ambitions. Take responsibility for your digital environment. Unfollow triggering accounts, disable recommendations where possible, and use content restrictions. You should decide what deserves your attention."
        ),
        DailyQuote(
            number = 27,
            category = "Time & Ambition",
            quote = "Every distraction has an opportunity cost.",
            lesson = "Time spent on unwanted habits is time unavailable for something else. That does not mean every minute must be productive, but your choices should reflect your priorities. Spend more time on activities that improve your health, knowledge, relationships, and future opportunities."
        ),
        DailyQuote(
            number = 28,
            category = "Time & Ambition",
            quote = "Your ambition cannot grow in a routine you refuse to change.",
            lesson = "Wanting a successful future while repeatedly protecting destructive routines creates a contradiction. Identify the habits that interfere with your responsibilities. Change your schedule, surroundings, and device usage. Ambition becomes meaningful only when your daily actions begin supporting it."
        ),
        DailyQuote(
            number = 29,
            category = "Time & Ambition",
            quote = "Protect your mornings by controlling your nights.",
            lesson = "Your morning routine often depends on your evening decisions. Avoid endless scrolling before bed, keep devices away from your sleeping area, and prepare tomorrow's tasks. A consistent sleep schedule supports concentration and makes it easier to follow your daily commitments."
        ),
        DailyQuote(
            number = 30,
            category = "Time & Ambition",
            quote = "Spend your energy creating something, not endlessly consuming something.",
            lesson = "Passive consumption can become an easy escape from difficult tasks. Redirect some of that time towards learning, building projects, exercising, or developing practical skills. Creation provides measurable progress and helps you build a stronger relationship with your own abilities."
        ),

        // 4. Triggers – Change your environment
        DailyQuote(
            number = 31,
            category = "Triggers",
            quote = "Do not keep the door open to a habit you want to leave.",
            lesson = "If certain websites or applications repeatedly trigger unwanted behaviour, make access harder. Use blockers, restricted browsing, and accountability settings. Environmental changes reduce the number of unnecessary decisions you must make when your self-control is already under pressure."
        ),
        DailyQuote(
            number = 32,
            category = "Triggers",
            quote = "Late-night isolation can become an invitation to old habits.",
            lesson = "Being alone is not inherently harmful, but unstructured late-night screen time can increase vulnerability to familiar routines. Create an evening schedule, keep devices outside your bedroom, and sleep at a consistent time. Make healthier choices easier before temptation appears."
        ),
        DailyQuote(
            number = 33,
            category = "Triggers",
            quote = "Remove the trigger instead of repeatedly testing your willpower.",
            lesson = "Constantly exposing yourself to triggering content while expecting perfect resistance is an inefficient strategy. Unfollow accounts, clear recommendations, and avoid websites that lead you towards unwanted behaviour. Prevention is often more reliable than depending on willpower in every situation."
        ),
        DailyQuote(
            number = 34,
            category = "Triggers",
            quote = "A better environment makes better decisions easier.",
            lesson = "Your surroundings influence your behaviour. Keep study materials accessible, exercise equipment ready, and distracting devices away during focused work. Arrange your environment so that healthy activities require less effort than the habits you are trying to change."
        ),
        DailyQuote(
            number = 35,
            category = "Triggers",
            quote = "When boredom knocks, answer with action.",
            lesson = "Boredom often creates opportunities for automatic scrolling. Prepare a short list of activities you can start immediately: walking, cleaning, reading, coding, or calling a friend. Having an alternative ready prevents you from repeatedly relying on the same digital escape."
        ),
        DailyQuote(
            number = 36,
            category = "Triggers",
            quote = "Do not feed curiosity that repeatedly takes you somewhere you regret.",
            lesson = "Sometimes unwanted behaviour begins with seemingly harmless searching or browsing. Recognise the early stages of your personal pattern. You do not need to follow every curiosity online. Close the page and redirect your attention before the routine develops further."
        ),
        DailyQuote(
            number = 37,
            category = "Triggers",
            quote = "Your phone needs boundaries just like your time does.",
            lesson = "Unlimited access creates unlimited opportunities for distraction. Establish screen-free hours, use app restrictions, and avoid taking your phone into bed. These practical rules reduce unnecessary exposure and help you develop a healthier relationship with technology."
        ),
        DailyQuote(
            number = 38,
            category = "Triggers",
            quote = "Make the healthy choice convenient and the unhealthy habit difficult.",
            lesson = "Behaviour is influenced by convenience. Keep distracting applications blocked during work, store your phone away from your desk, and prepare useful activities in advance. You do not need extraordinary willpower when your environment already supports the decisions you want to make."
        ),
        DailyQuote(
            number = 39,
            category = "Triggers",
            quote = "A clean digital environment protects your attention.",
            lesson = "Your feeds, search history, subscriptions, and recommendations influence what appears on your screen. Remove content that repeatedly triggers unwanted habits. Curate your digital environment intentionally, and remember that online platforms do not automatically understand or prioritise your personal goals."
        ),
        DailyQuote(
            number = 40,
            category = "Triggers",
            quote = "The best temptation strategy is sometimes to walk away.",
            lesson = "You do not need to prove that you can resist every situation. Leaving a triggering environment is a valid decision. Put your phone down, change rooms, or go outside. Avoiding unnecessary exposure is a sign of practical judgement, not weakness."
        ),

        // 5. Self-respect – Stop using shame
        DailyQuote(
            number = 41,
            category = "Self-respect",
            quote = "Your worth is not measured by your worst habit.",
            lesson = "Struggling with pornography does not make you worthless or incapable of change. Separate your identity from your behaviour. Accept responsibility for your choices without attacking yourself. Self-respect creates a healthier foundation for change than humiliation or constant self-criticism."
        ),
        DailyQuote(
            number = 42,
            category = "Self-respect",
            quote = "You can take responsibility without hating yourself.",
            lesson = "Responsibility means acknowledging consequences and changing behaviour. Self-hatred usually adds emotional suffering without providing a practical solution. Treat yourself honestly, identify what needs improvement, and take measurable action. You deserve accountability and compassion at the same time."
        ),
        DailyQuote(
            number = 43,
            category = "Self-respect",
            quote = "A setback is information, not a final verdict.",
            lesson = "If you return to an unwanted habit, investigate what happened. Identify the trigger, the time, and the decision that preceded it. Then adjust your plan. One setback does not erase previous progress, but repeating the same pattern without learning wastes an opportunity."
        ),
        DailyQuote(
            number = 44,
            category = "Self-respect",
            quote = "Never allow guilt to become another escape.",
            lesson = "Excessive guilt can lead to avoidance, secrecy, and further unwanted behaviour. Instead of repeatedly criticising yourself, take a practical step. Clean up your digital environment, return to your responsibilities, and seek support if the behaviour feels difficult to control."
        ),
        DailyQuote(
            number = 45,
            category = "Self-respect",
            quote = "Respect yourself enough to keep the promises that matter.",
            lesson = "Make realistic commitments rather than dramatic declarations. If you decide to avoid pornography during study hours or keep your phone outside your bedroom, follow through. Each fulfilled commitment builds trust in your ability to manage your own behaviour."
        ),
        DailyQuote(
            number = 46,
            category = "Self-respect",
            quote = "You are allowed to restart without announcing it.",
            lesson = "Personal improvement does not require public declarations. You can quietly change your routines, establish boundaries, and seek help. Focus on consistency instead of proving something to other people. Your progress matters more than the attention you receive for talking about it."
        ),
        DailyQuote(
            number = 47,
            category = "Self-respect",
            quote = "Shame hides problems; honesty gives them room to change.",
            lesson = "Hiding struggles can make them harder to address. If the behaviour is affecting your life, consider speaking with a trusted person or qualified mental health professional. Honest conversations can provide perspective, accountability, and support without reducing you to a single habit."
        ),
        DailyQuote(
            number = 48,
            category = "Self-respect",
            quote = "Do not punish your body for having normal human desires.",
            lesson = "Sexual desire is a normal part of being human. The objective is not to eliminate sexuality or feel guilty about every thought. It is to build healthy boundaries and prevent compulsive behaviour from interfering with your responsibilities and well-being."
        ),
        DailyQuote(
            number = 49,
            category = "Self-respect",
            quote = "Progress is measured by healthier choices, not perfect appearances.",
            lesson = "Real change is not about looking disciplined online. It is about how you actually manage your time, emotions, and behaviour. Track meaningful improvements such as better sleep, reduced unwanted browsing, improved concentration, and healthier relationships."
        ),
        DailyQuote(
            number = 50,
            category = "Self-respect",
            quote = "Forgive the mistake, but do not repeat the excuse.",
            lesson = "Forgiveness helps you move forward, but it should not become permission to ignore patterns. Understand why the setback happened and make a specific adjustment. A mature response combines self-respect with accountability and turns mistakes into practical lessons."
        ),

        // 6. Relationships – Choose real connection
        DailyQuote(
            number = 51,
            category = "Relationships",
            quote = "Real connection requires more than a screen can provide.",
            lesson = "Online sexual content cannot replace mutual affection, trust, communication, or shared experiences. Invest time in genuine relationships. Listen to people, spend time together, and develop emotional intimacy. Healthy relationships require respect and effort rather than unrealistic expectations."
        ),
        DailyQuote(
            number = 52,
            category = "Relationships",
            quote = "Never compare a real person with an edited fantasy.",
            lesson = "Pornographic content may involve performance, editing, and unrealistic representations of intimacy. Comparing real relationships against those portrayals can create unfair expectations. Understand that real intimacy includes communication, vulnerability, consent, patience, and mutual respect."
        ),
        DailyQuote(
            number = 53,
            category = "Relationships",
            quote = "Respect begins when you see people as people, not content.",
            lesson = "Every person has feelings, boundaries, dignity, and individuality. Avoid developing habits that reduce others to objects for consumption. Practise empathy in your everyday interactions. Respectful attitudes matter both online and offline."
        ),
        DailyQuote(
            number = 54,
            category = "Relationships",
            quote = "Love is built through presence, not endless digital escape.",
            lesson = "Strong relationships grow through meaningful conversations, reliability, and shared experiences. If digital habits are taking time away from people you care about, create healthier boundaries. Give genuine attention to your relationships rather than being physically present but mentally distracted."
        ),
        DailyQuote(
            number = 55,
            category = "Relationships",
            quote = "Do not let unrealistic expectations damage genuine intimacy.",
            lesson = "Real relationships are not scripted performances. People have different preferences, boundaries, emotions, and experiences. Develop realistic expectations and communicate openly. Healthy intimacy depends on mutual consent and understanding, not on copying what you see in online entertainment."
        ),
        DailyQuote(
            number = 56,
            category = "Relationships",
            quote = "A person deserves respect even when nobody is watching.",
            lesson = "Your values should remain consistent in private and public situations. Treat others with dignity regardless of whether your behaviour is visible. Developing respect in your thoughts and actions strengthens the foundation for healthier relationships."
        ),
        DailyQuote(
            number = 57,
            category = "Relationships",
            quote = "Attention is one of the simplest ways to show someone they matter.",
            lesson = "Being present means listening, responding thoughtfully, and putting away distractions during meaningful conversations. Reduce unnecessary screen use when spending time with people you care about. Strong relationships develop through repeated moments of genuine attention."
        ),
        DailyQuote(
            number = 58,
            category = "Relationships",
            quote = "Do not seek intimacy from content when you need human connection.",
            lesson = "Sometimes the urge to consume sexual content may be connected to loneliness or emotional discomfort. Identify the actual need. A conversation, friendship, or meaningful activity may address that feeling more effectively than another period of isolated browsing."
        ),
        DailyQuote(
            number = 59,
            category = "Relationships",
            quote = "Healthy intimacy is based on consent, not performance.",
            lesson = "Online portrayals do not establish how real people should behave. Consent, comfort, honesty, and mutual respect are essential. Learn to communicate boundaries and respect another person's choices. Real intimacy should never depend on pressure or unrealistic expectations."
        ),
        DailyQuote(
            number = 60,
            category = "Relationships",
            quote = "Protect the relationships that make your life meaningful.",
            lesson = "Your relationships need time, trust, and emotional availability. If an unwanted habit is interfering with these things, address it honestly. Set boundaries around your screen usage and invest in the people and experiences that contribute to your well-being."
        ),

        // 7. Mental strength – Handle difficult moments
        DailyQuote(
            number = 61,
            category = "Mental Strength",
            quote = "You do not have to obey every thought that enters your mind.",
            lesson = "Thoughts arise automatically, and some may be uncomfortable or distracting. You can acknowledge them without acting on them. Practise returning your attention to the task in front of you. This ability helps you manage urges without turning them into unnecessary battles."
        ),
        DailyQuote(
            number = 62,
            category = "Mental Strength",
            quote = "Learn to sit with discomfort without escaping immediately.",
            lesson = "Boredom, stress, and loneliness are uncomfortable but manageable feelings. Escaping every uncomfortable moment can reinforce dependence on quick stimulation. Practise tolerating short periods of discomfort through walking, breathing, journaling, or completing a difficult task."
        ),
        DailyQuote(
            number = 63,
            category = "Mental Strength",
            quote = "Your mind needs training, not constant stimulation.",
            lesson = "Endless novelty can make ordinary tasks feel less interesting. Create periods without social media, unnecessary browsing, or entertainment. Read, study, exercise, and work on challenging projects. Give your attention opportunities to engage deeply rather than constantly switching between stimuli."
        ),
        DailyQuote(
            number = 64,
            category = "Mental Strength",
            quote = "Strength is not the absence of temptation; it is the ability to choose.",
            lesson = "You may experience urges even after making substantial progress. That does not mean you have failed. What matters is how you respond. Continue practising healthy decisions rather than expecting permanent freedom from every uncomfortable thought or feeling."
        ),
        DailyQuote(
            number = 65,
            category = "Mental Strength",
            quote = "Stop running from emotions you need to understand.",
            lesson = "Sometimes unwanted habits become a way to avoid difficult emotions. Learn to identify what you are feeling and what may have caused it. Journaling, exercise, honest conversations, and professional support can help you develop healthier ways to cope."
        ),
        DailyQuote(
            number = 66,
            category = "Mental Strength",
            quote = "Patience is stronger than an impulsive reaction.",
            lesson = "Behavioural change takes repetition and time. Expecting instant results can create frustration and unrealistic pressure. Focus on your daily choices, monitor patterns, and adjust your approach. Patience helps you stay consistent when improvement is slower than you expected."
        ),
        DailyQuote(
            number = 67,
            category = "Mental Strength",
            quote = "You cannot control every urge, but you can control your next action.",
            lesson = "The appearance of an urge is not necessarily voluntary. Your response, however, can be influenced by planning and practice. Use practical techniques such as delaying, leaving triggering environments, and switching activities. Focus on what is within your control."
        ),
        DailyQuote(
            number = 68,
            category = "Mental Strength",
            quote = "Do not turn one difficult evening into an entire difficult week.",
            lesson = "A setback does not require abandoning your plan. Return to your normal schedule as soon as possible. Avoid all-or-nothing thinking. The faster you resume healthy routines, the less likely one difficult moment will become an excuse for repeated behaviour."
        ),
        DailyQuote(
            number = 69,
            category = "Mental Strength",
            quote = "Mental strength is built in ordinary moments.",
            lesson = "You develop self-control through small everyday decisions. Put your phone away during meals, finish your work before entertainment, and maintain your sleep schedule. These habits may seem unrelated, but they strengthen the routines that support your larger goals."
        ),
        DailyQuote(
            number = 70,
            category = "Mental Strength",
            quote = "You do not need perfect motivation to make a better choice.",
            lesson = "Motivation changes from day to day. Build routines that continue even when you feel tired or uninterested. Use schedules, blockers, accountability, and prepared alternatives. A dependable system is more useful than waiting until you feel inspired."
        ),

        // 8. Recovery – Build a sustainable system
        DailyQuote(
            number = 71,
            category = "Recovery",
            quote = "A new habit needs a place in your daily schedule.",
            lesson = "Removing an unwanted behaviour leaves time and space that should be filled intentionally. Create a routine that includes learning, exercise, relaxation, and social interaction. Replacement activities give your day structure and reduce reliance on familiar digital escapes."
        ),
        DailyQuote(
            number = 72,
            category = "Recovery",
            quote = "Track your behaviour to understand your progress.",
            lesson = "Record triggers, screen time, successful boundaries, and setbacks without judging yourself. Patterns become easier to recognise when you can see them. Use the information to improve your plan. Tracking is valuable when it leads to action rather than obsession."
        ),
        DailyQuote(
            number = 73,
            category = "Recovery",
            quote = "Small improvements repeated consistently create meaningful change.",
            lesson = "You do not need to transform your entire lifestyle overnight. Begin with a few realistic boundaries and maintain them. Gradually introduce healthier activities and stronger restrictions. Sustainable progress usually comes from systems you can continue during ordinary, difficult weeks."
        ),
        DailyQuote(
            number = 74,
            category = "Recovery",
            quote = "Make your recovery plan stronger than your excuses.",
            lesson = "Decide in advance what you will do when an urge appears. Keep your phone outside your bedroom, block triggering websites, and identify someone you can contact. A prepared response reduces the need to invent solutions when you feel vulnerable."
        ),
        DailyQuote(
            number = 75,
            category = "Recovery",
            quote = "Do not measure your entire life by a single streak.",
            lesson = "Streaks can encourage consistency, but they do not capture every aspect of progress. Also measure concentration, sleep, relationships, responsibilities, and emotional well-being. If a streak ends, use the experience to learn rather than concluding that all progress has disappeared."
        ),
        DailyQuote(
            number = 76,
            category = "Recovery",
            quote = "Your environment should remind you of your goals.",
            lesson = "Make your surroundings support your intentions. Keep a study plan visible, schedule exercise, and use digital restrictions. Reminders and preparation reduce dependence on memory and motivation. Design your environment to make healthy routines easier to maintain."
        ),
        DailyQuote(
            number = 77,
            category = "Recovery",
            quote = "Ask for support before the problem becomes overwhelming.",
            lesson = "You do not need to manage every struggle alone. If pornography use feels compulsive or continues despite negative consequences, consider speaking with a qualified therapist or counsellor. Seeking help is a practical response, not evidence of weakness or failure."
        ),
        DailyQuote(
            number = 78,
            category = "Recovery",
            quote = "A setback should improve your strategy, not destroy your confidence.",
            lesson = "Review what led to the unwanted behaviour and identify one change that could prevent a similar situation. Perhaps you need better sleep, stronger website restrictions, or more social interaction. Recovery becomes more effective when setbacks produce useful adjustments."
        ),
        DailyQuote(
            number = 79,
            category = "Recovery",
            quote = "Consistency matters more than dramatic declarations.",
            lesson = "Public promises can create pressure without changing your daily behaviour. Focus on practical actions you can repeat. Establish a bedtime, reduce triggering content, and follow a structured routine. Quiet consistency produces more meaningful results than emotional commitments."
        ),
        DailyQuote(
            number = 80,
            category = "Recovery",
            quote = "Build systems that protect you when motivation disappears.",
            lesson = "Motivation is unreliable. Website blockers, screen-time limits, accountability arrangements, and device-free routines can help maintain boundaries during difficult periods. Use tools intelligently, but remember that technology supports your decisions; it cannot make every decision for you."
        ),

        // 9. Identity – Become intentional
        DailyQuote(
            number = 81,
            category = "Identity",
            quote = "You are more than the content you consume.",
            lesson = "Your identity includes your values, abilities, relationships, responsibilities, and ambitions. Do not define yourself entirely by one behaviour. Focus on developing the qualities and skills that matter to you while taking responsibility for the habits you want to change."
        ),
        DailyQuote(
            number = 82,
            category = "Identity",
            quote = "Become someone who keeps control of his attention.",
            lesson = "Attention determines what receives your time and effort. Practise directing it towards meaningful tasks. Set clear priorities, reduce digital distractions, and complete what you start. Managing attention is an important skill in education, work, and personal life."
        ),
        DailyQuote(
            number = 83,
            category = "Identity",
            quote = "Your character is shaped by repeated decisions.",
            lesson = "Character is not established through motivational statements. It develops through everyday choices, including the decisions nobody sees. Be honest, follow through on commitments, respect boundaries, and take responsibility. Repeated behaviour gradually becomes part of your normal way of living."
        ),
        DailyQuote(
            number = 84,
            category = "Identity",
            quote = "Choose the person you want to become before choosing the next distraction.",
            lesson = "Think about your values and long-term direction before acting impulsively. Ask whether the next choice supports your priorities. This simple pause creates a connection between your ambitions and everyday behaviour, making decisions more intentional and less automatic."
        ),
        DailyQuote(
            number = 85,
            category = "Identity",
            quote = "Your standards matter most when nobody is enforcing them.",
            lesson = "External restrictions can help, but personal responsibility matters too. Build routines that reflect your values even when nobody is monitoring you. Choose boundaries because they improve your life, not merely because someone else expects you to follow them."
        ),
        DailyQuote(
            number = 86,
            category = "Identity",
            quote = "Do not chase an imaginary perfect version of yourself.",
            lesson = "Personal development is not about becoming flawless. It is about making steady improvements while accepting that mistakes happen. Set realistic goals, acknowledge progress, and address recurring problems. A sustainable approach is more effective than demanding perfection from yourself."
        ),
        DailyQuote(
            number = 87,
            category = "Identity",
            quote = "Self-respect means refusing to abandon your own priorities.",
            lesson = "If a habit repeatedly interferes with your responsibilities, take it seriously. Reorganise your time, seek support, and follow through on your decisions. Self-respect is not a feeling you wait for; it is reinforced through actions that protect your well-being."
        ),
        DailyQuote(
            number = 88,
            category = "Identity",
            quote = "Let your daily behaviour reflect your long-term values.",
            lesson = "Values become meaningful when they influence actual decisions. If you value education, protect study time. If you value relationships, be present. If you value self-control, establish boundaries. Aligning actions with values creates a more intentional and consistent life."
        ),
        DailyQuote(
            number = 89,
            category = "Identity",
            quote = "Do not let temporary pleasure become your permanent priority.",
            lesson = "Enjoyment is part of a healthy life, but it should not repeatedly override important responsibilities. Evaluate how much time and attention your habits consume. Make room for recreation while ensuring that your education, health, and relationships remain priorities."
        ),
        DailyQuote(
            number = 90,
            category = "Identity",
            quote = "You are responsible for the direction of your habits.",
            lesson = "You may not control every thought, emotion, or external influence, but you can take steps to shape your routines. Change your surroundings, seek guidance, and practise healthier responses. Responsibility means taking practical action rather than waiting for circumstances to change."
        ),

        // 10. Freedom – Move forward
        DailyQuote(
            number = 91,
            category = "Freedom",
            quote = "Freedom is having choices instead of feeling controlled by urges.",
            lesson = "Real freedom does not mean never experiencing temptation. It means having the ability to make decisions that reflect your values. Build that ability through boundaries, awareness, and consistent practice. Your objective is greater control over your behaviour, not fear of your own thoughts."
        ),
        DailyQuote(
            number = 92,
            category = "Freedom",
            quote = "Your life is bigger than one digital habit.",
            lesson = "There are skills to learn, relationships to build, places to explore, and experiences to enjoy. Do not let one struggle consume your entire identity. Address it responsibly while continuing to participate in the meaningful parts of your life."
        ),
        DailyQuote(
            number = 93,
            category = "Freedom",
            quote = "The goal is not to fear sexuality; it is to develop a healthy relationship with it.",
            lesson = "Sexuality is a normal part of human life. The problem is not automatically sexual interest or occasional pornography use. Concern arises when behaviour becomes difficult to control or harms your well-being. Build healthy boundaries without developing unnecessary shame."
        ),
        DailyQuote(
            number = 94,
            category = "Freedom",
            quote = "Stop counting only what you gave up; count what you are building.",
            lesson = "Change should involve more than avoiding unwanted content. Build fitness, technical skills, friendships, confidence, and meaningful routines. Track what you gain through healthier decisions. A positive direction gives you something worthwhile to work towards beyond simply resisting temptation."
        ),
        DailyQuote(
            number = 95,
            category = "Freedom",
            quote = "Your next chapter begins with the next responsible decision.",
            lesson = "You do not need to wait for a new month, year, or perfect opportunity. Make one useful decision now. Close the distracting tab, finish your task, take a walk, or get proper sleep. Meaningful change starts with immediate action."
        ),
        DailyQuote(
            number = 96,
            category = "Freedom",
            quote = "Do not surrender your attention to something that adds no lasting value.",
            lesson = "Evaluate your online habits honestly. If something repeatedly consumes time while leaving you dissatisfied, consider reducing or removing it. Redirect that attention towards activities that support your personal goals and contribute positively to your everyday life."
        ),
        DailyQuote(
            number = 97,
            category = "Freedom",
            quote = "A disciplined life creates room for a meaningful life.",
            lesson = "Healthy boundaries help protect time for education, recreation, fitness, and relationships. Discipline should not make life miserable or eliminate enjoyment. It should help you choose activities intentionally instead of allowing one habit to dominate your schedule."
        ),
        DailyQuote(
            number = 98,
            category = "Freedom",
            quote = "You do not escape a trap by staring at it forever.",
            lesson = "Constantly thinking about the habit can keep your attention centred on it. Build interests and routines beyond recovery. Work towards goals, develop friendships, and enjoy healthy activities. Let personal growth become a major part of your life rather than making avoidance your entire identity."
        ),
        DailyQuote(
            number = 99,
            category = "Freedom",
            quote = "Your past explains your struggle; it does not have to determine your future.",
            lesson = "Previous behaviour may reveal patterns, triggers, and unmet needs. Use that information to make better decisions. You cannot rewrite your past, but you can change your routines, seek support, and build a healthier relationship with technology and yourself."
        ),
        DailyQuote(
            number = 100,
            category = "Freedom",
            quote = "Escape the trap. Reclaim your attention. Build your life.",
            lesson = "The ultimate goal is not simply to stop watching pornography. It is to regain control over your time, choices, and priorities. Develop meaningful relationships, strengthen your skills, care for your health, and pursue your ambitions. Build a life that reflects your values."
        )
    )
}

import json, sys, os, re
OUT = sys.argv[1]; JAVA = sys.argv[2]
L = {}
def add(k, es, en): L[k] = (es, en)
def many(prefix, pairs):
    for i,(es,en) in enumerate(pairs): add(f"{prefix}.{i}", es, en)

# ---------------- Entidades / ítems ----------------
ents = {"wizard":("Mago Errante","Wandering Wizard"),"royal_npc":("Noble del Reino","Kingdom Noble"),
 "royal_npc.king":("Rey","King"),"royal_npc.queen":("Reina","Queen"),"royal_npc.princess":("Princesa","Princess"),
 "royal_npc.prince":("Príncipe","Prince"),"royal_knight":("Caballero Real","Royal Knight"),"dark_knight":("Caballero Oscuro","Dark Knight"),
 "dark_wizard":("Mago Maligno","Dark Wizard"),"dark_skeleton":("Esqueleto Oscuro","Dark Skeleton"),"frost_king":("Rey Helado","Frost King"),
 "frozen_zombie":("Zombi Congelado","Frozen Zombie"),"skeleton_mage":("Mago Esqueleto","Skeleton Mage"),"sky_dragon":("Dragón Carmesí","Crimson Dragon"),
 "ice_shard":("Esquirla de Hielo","Ice Shard"),"dark_bolt":("Proyectil Sombrío","Shadow Bolt")}
for k,(es,en) in ents.items(): add("entity.darkrealm."+k, es, en)
eggs = {"wizard":("Mago Errante","Wandering Wizard"),"royal_npc":("Noble del Reino","Kingdom Noble"),"royal_knight":("Caballero Real","Royal Knight"),
 "dark_knight":("Caballero Oscuro","Dark Knight"),"dark_wizard":("Mago Maligno","Dark Wizard"),"dark_skeleton":("Esqueleto Oscuro","Dark Skeleton"),
 "frost_king":("Rey Helado","Frost King"),"frozen_zombie":("Zombi Congelado","Frozen Zombie"),"skeleton_mage":("Mago Esqueleto","Skeleton Mage")}
for k,(es,en) in eggs.items(): add(f"item.darkrealm.{k}_spawn_egg", "Huevo de "+es, en+" Spawn Egg")
add("item.darkrealm.frost_heart","Corazón del Rey Helado","Heart of the Frost King")
add("item.darkrealm.frost_shard","Esquirla de Escarcha","Frost Shard")
add("tooltip.darkrealm.frost_heart","Aún late, lento y frío. Los magos pagarían una fortuna por él.","It still beats, slow and cold. Wizards would pay a fortune for it.")
add("tooltip.darkrealm.frost_shard","Hielo que nunca se derrite.","Ice that never melts.")

# ---------------- Luna de sangre / dragón ----------------
add("event.darkrealm.blood_moon.start","La luna se tiñe de sangre... las sombras despiertan.","The moon bleeds red... the shadows awaken.")
add("event.darkrealm.blood_moon.end","La luna de sangre se desvanece con el alba.","The blood moon fades with the dawn.")
add("event.darkrealm.blood_moon.dragon","Un rugido antiguo rasga el cielo escarlata...","An ancient roar tears through the scarlet sky...")
add("event.darkrealm.blood_moon.no_sleep","No puedes dormir bajo la luna de sangre.","You cannot sleep under the blood moon.")
add("event.darkrealm.sky_dragon","Una sombra colosal cruza la luna... un dragón carmesí se aleja rugiendo hacia el horizonte.","A colossal shadow crosses the moon... a crimson dragon roars away toward the horizon.")

# ---------------- Estructuras ----------------
st = {"castle":("Castillo del Reino","Kingdom Castle"),"castle_frontier":("Castillo Fronterizo","Frontier Castle"),
 "dark_castle":("Fortaleza del Caballero Caído","Fortress of the Fallen Knight"),"wizard_tower":("Torre del Mago","Wizard Tower"),
 "ruined_fort":("Fuerte en Ruinas","Ruined Fort"),"watchtower":("Atalaya del Reino","Kingdom Watchtower"),
 "dark_chapel":("Capilla Profanada","Desecrated Chapel"),"ice_castle":("Ruinas del Castillo de Hielo","Ruins of the Ice Castle")}
for k,(es,en) in st.items(): add("structure.darkrealm."+k, es, en)
add("discover.darkrealm.found","Has descubierto","You discovered")
add("discover.darkrealm.legendary","Un lugar legendario... los habitantes del reino hablarán de esto.","A legendary place... the people of the kingdom will speak of this.")

# ---------------- Diálogos por momento del día ----------------
D = {
"king": {
 "dawn":[("El alba llega gris otra vez. Aun así, cada amanecer es una batalla ganada.","Dawn comes grey again. Still, every sunrise is a battle won."),
         ("Madrugas como un soldado, viajero. Me agrada.","You rise early like a soldier, traveler. I like that."),
         ("Las antorchas de la muralla se apagan... y yo sigo contando a mis muertos.","The torches on the walls go out... and I keep counting my dead.")],
 "day":[("Estas montañas han visto caer a cien reinos. El nuestro no será el siguiente.","These mountains have seen a hundred kingdoms fall. Ours will not be next."),
        ("Viajero, mi corona pesa más que cualquier armadura.","Traveler, my crown weighs more than any armor."),
        ("Dicen que los dragones volverán. Que vengan; mis caballeros esperan.","They say the dragons will return. Let them come; my knights are waiting.")],
 "night":[("De noche no soy rey. Solo soy un hombre que escucha a los muertos arañar la puerta.","At night I am no king. Only a man listening to the dead scratch at the door."),
          ("Cierra bien las puertas. La oscuridad tiene memoria.","Bar the doors well. The darkness remembers."),
          ("Cuando la luna sangra, hasta los muros de piedra tiemblan.","When the moon bleeds, even stone walls tremble.")]},
"queen": {
 "dawn":[("El rocío de la mañana huele a esperanza. Hace tiempo que no lo olía.","Morning dew smells of hope. I had forgotten that scent."),
         ("Recé toda la noche. Parece que alguien escuchó.","I prayed all night. It seems someone listened."),
         ("Las primeras luces son las más honestas, viajero.","The first light is the most honest, traveler.")],
 "day":[("Las noches son largas en el castillo. Agradezco tu visita.","The nights are long in the castle. I'm grateful for your visit."),
        ("Cuidado con los magos de túnica negra. Su sonrisa oculta ceniza.","Beware the wizards in black robes. Their smiles hide ashes."),
        ("En mi juventud, el cielo era azul. Ahora solo hay luna y bruma.","In my youth the sky was blue. Now there is only moon and mist.")],
 "night":[("Que la luz de las antorchas te guíe, viajero.","May the torchlight guide you, traveler."),
          ("No mires mucho tiempo a la luna. Hay cosas que te devuelven la mirada.","Don't stare at the moon too long. Some things stare back."),
          ("Mi hija duerme mal. Sueña con un rey de hielo que la llama por su nombre.","My daughter sleeps poorly. She dreams of an ice king calling her name.")]},
"princess": {
 "dawn":[("¡Mira el cielo! Por un instante parece pintado de rosa.","Look at the sky! For a moment it looks painted pink."),
         ("Me escapé al jardín antes de que despertara mi padre. No se lo digas.","I sneaked into the garden before my father woke. Don't tell him."),
         ("Al amanecer los pájaros cantan como si nada malo existiera.","At dawn the birds sing as if nothing bad existed.")],
 "day":[("¿Has visto un dragón? Dicen que escupen fuego morado.","Have you seen a dragon? They say they breathe purple fire."),
        ("Si encuentras una flor azul en la montaña, tráemela.","If you find a blue flower on the mountain, bring it to me."),
        ("A veces escucho cantos en el bosque. No son humanos.","Sometimes I hear singing in the forest. It isn't human.")],
 "night":[("Mi padre no me deja salir del castillo después del anochecer.","My father won't let me leave the castle after dark."),
          ("Cuento las estrellas para no contar los aullidos.","I count the stars so I don't count the howls."),
          ("¿Crees que las estrellas también tienen miedo de la oscuridad?","Do you think the stars are afraid of the dark too?")]},
"prince": {
 "dawn":[("Entreno cada mañana. Los caballeros oscuros no me asustan.","I train every morning. Dark knights don't scare me."),
         ("El amanecer es la mejor hora para afilar una espada.","Dawn is the best hour to sharpen a blade."),
         ("¿Una carrera hasta la muralla? ...Bueno, quizá mañana.","A race to the wall? ...Well, maybe tomorrow.")],
 "day":[("Algún día seré rey, pero ahora solo quiero una espada.","Someday I'll be king, but right now I just want a sword."),
        ("Mi caballo es el más rápido del reino. No lo toques.","My horse is the fastest in the kingdom. Don't touch it."),
        ("Hay una cripta bajo el castillo. Dicen que algo se mueve allí.","There's a crypt under the castle. They say something moves down there.")],
 "night":[("Mi padre dice que soy demasiado joven para la guardia nocturna. Se equivoca.","My father says I'm too young for the night watch. He's wrong."),
          ("Escucha... ¿oyes huesos crujiendo? Yo sí.","Listen... do you hear bones creaking? I do."),
          ("Si atacan esta noche, pelearé a tu lado.","If they attack tonight, I'll fight by your side.")]},
"knight": {
 "dawn":[("Cambio de guardia. Otra noche sobrevivida.","Changing of the guard. Another night survived."),
         ("El sol sale y los no-muertos arden. Mi momento favorito.","The sun rises and the undead burn. My favorite moment."),
         ("Llevo toda la noche despierto. Habla rápido, forastero.","I've been awake all night. Speak quickly, stranger.")],
 "day":[("Por el reino y por la corona.","For the kingdom and the crown."),
        ("Mantente alerta, forastero. Las sombras tienen ojos.","Stay alert, stranger. Shadows have eyes."),
        ("Si ves un yelmo negro con ojos rojos, corre.","If you see a black helm with red eyes, run.")],
 "night":[("Mi espada no ha descansado desde la última luna roja.","My sword hasn't rested since the last red moon."),
          ("De noche no se patrulla solo. Nunca.","At night you never patrol alone. Never."),
          ("Oigo pasos más allá de la muralla. No son de los nuestros.","I hear footsteps beyond the wall. They aren't ours.")]},
"wizard": {
 "dawn":[("El alba debilita los conjuros oscuros. Buen momento para negociar.","Dawn weakens dark spells. A good time to trade."),
         ("He leído las estrellas toda la noche. Dicen cosas inquietantes.","I read the stars all night. They say unsettling things."),
         ("Mis pociones reposan mejor con la primera luz.","My potions settle best in the first light.")],
 "day":[("Todo tiene un precio, incluso la magia. Sobre todo la magia.","Everything has a price, even magic. Especially magic."),
        ("Busco gente valiente. O imprudente. Me sirven ambas.","I'm looking for brave people. Or reckless ones. Either will do."),
        ("No toques ese frasco. No, ese tampoco.","Don't touch that flask. No, not that one either.")],
 "night":[("La noche es para los que saben escuchar. Y para los que saben huir.","The night is for those who listen. And for those who know how to run."),
          ("Mis colegas de túnica negra caminan ahora. Ten cuidado.","My black-robed colleagues walk now. Be careful."),
          ("Bajo esta luna, hasta mis ingredientes susurran.","Under this moon, even my ingredients whisper.")]},
}
for role, per in D.items():
    for p, lines in per.items(): many(f"dialog.darkrealm.{role}.{p}", lines)

many("dialog.darkrealm.bloodmoon", [
 ("¡La luna sangra! Quédate cerca de las antorchas.","The moon bleeds! Stay near the torches."),
 ("Esta luz roja despierta lo que debería seguir enterrado.","This red light wakes what should stay buried."),
 ("No duermas esta noche. Nadie duerme bajo la luna de sangre.","Don't sleep tonight. Nobody sleeps under the blood moon."),
 ("Dicen que en noches como esta un dragón cruza el cielo sin mirar atrás.","They say on nights like this a dragon crosses the sky without looking back."),
 ("Si oyes un rugido sobre las nubes... no levantes la vista.","If you hear a roar above the clouds... don't look up.")])
many("dialog.darkrealm.rumor", [
 ("¿Has oído hablar del Castillo de Hielo? Dicen que en las tierras nevadas un antiguo Rey duerme congelado en su trono.","Have you heard of the Ice Castle? They say in the snowy lands an ancient King sleeps frozen on his throne."),
 ("Mi abuelo juraba que el Rey Helado fue humano una vez. Amó tanto el invierno que el invierno se lo quedó.","My grandfather swore the Frost King was human once. He loved winter so much that winter kept him."),
 ("Los cazadores del norte ya no vuelven. Hablan de muertos con escarcha en los ojos que protegen unas ruinas de hielo.","Hunters in the north don't come back anymore. They speak of dead men with frost in their eyes guarding ruins of ice."),
 ("Dicen que si te acercas al trono de hielo, el Rey Helado despierta... y que primero te habla.","They say if you approach the ice throne, the Frost King wakes... and that he speaks to you first."),
 ("Un dragón rojo como la sangre seca vuela en las lunas rojas. Nunca ataca. Solo se aleja rugiendo, como si huyera de algo peor.","A dragon red as dried blood flies on red moons. It never attacks. It just roars and flies away, as if fleeing something worse."),
 ("Magos esqueleto. Así los llaman. Atacan aldeas y reinos cuando creen que nadie mira.","Skeleton mages. That's what they're called. They raid villages and kingdoms when they think nobody is watching."),
 ("Hay una fortaleza negra donde un caballero caído aún monta guardia. Nadie sabe a quién sirve.","There is a black fortress where a fallen knight still stands guard. No one knows whom he serves."),
 ("En una capilla del bosque oscuro ya no rezan a los dioses. Rezan a otra cosa.","In a chapel in the dark forest they no longer pray to the gods. They pray to something else.")])
many("dialog.darkrealm.rumor_known", [
 ("Así que el Castillo de Hielo existe... Lo veo en tus ojos. Aún tienes escarcha en las pestañas.","So the Ice Castle is real... I see it in your eyes. There's still frost on your lashes."),
 ("Volviste de las ruinas de hielo. Pocos pueden decir eso.","You came back from the ice ruins. Few can say that."),
 ("Cuéntame del trono de hielo. ¿De verdad el Rey sigue allí sentado?","Tell me about the ice throne. Is the King really still sitting there?")])

# ---------------- Memoria ----------------
many("dialog.darkrealm.memory.helped", [
 ("%s... nunca olvidaré que me salvaste la vida.","%s... I will never forget that you saved my life."),
 ("¡%s! Mi salvador. Siempre tendrás un lugar junto al fuego.","%s! My savior. You will always have a place by the fire."),
 ("Todavía sueño con aquel monstruo. Y contigo, apartándolo de mí. Gracias, %s.","I still dream of that monster. And of you, pulling it away from me. Thank you, %s."),
 ("Me ayudaste cuando nadie más lo hizo, %s. Eso no se olvida.","You helped me when no one else did, %s. That is not forgotten.")])
many("dialog.darkrealm.memory.boss_self", [
 ("¡Es %s! ¡Quien derrotó al Rey Helado! Los bardos ya cantan tu nombre.","It's %s! The one who defeated the Frost King! The bards already sing your name."),
 ("Dicen que el invierno lloró cuando cayó su rey. Y que tú, %s, sostenías la espada.","They say winter wept when its king fell. And that you, %s, held the sword."),
 ("Los niños juegan a ser %s, el que rompió la corona de hielo.","The children play at being %s, the one who shattered the ice crown."),
 ("Desde que venciste al Rey Helado, las noches parecen menos frías.","Since you defeated the Frost King, the nights feel less cold.")])
many("dialog.darkrealm.memory.boss_other", [
 ("¿Sabías que %s derrotó al Rey Helado? Ojalá hubiera estado allí.","Did you know %s defeated the Frost King? I wish I'd been there."),
 ("Todo el reino habla de %s y su hazaña en el castillo de hielo.","The whole kingdom talks about %s and their feat at the ice castle."),
 ("El Rey Helado ha caído. Dicen que fue obra de %s.","The Frost King has fallen. They say it was %s's doing.")])
many("dialog.darkrealm.memory.found_ice", [
 ("Encontraste el Castillo de Hielo... ¿Lo viste? ¿Al Rey en su trono?","You found the Ice Castle... Did you see him? The King on his throne?"),
 ("Hueles a nieve antigua. Estuviste en las ruinas heladas, ¿verdad?","You smell of ancient snow. You were in the frozen ruins, weren't you?"),
 ("Pocos han visto el Castillo de Hielo y han vuelto para contarlo.","Few have seen the Ice Castle and returned to tell of it.")])
many("dialog.darkrealm.memory.found_dark", [
 ("Estuviste en la Fortaleza del Caballero Caído. Hay sombras pegadas a tu capa.","You were in the Fortress of the Fallen Knight. Shadows cling to your cloak."),
 ("¿Es cierto que el Caballero Caído aún vigila su fortaleza negra?","Is it true the Fallen Knight still watches over his black fortress?"),
 ("Volviste de la fortaleza negra. Eres más valiente de lo que pareces.","You came back from the black fortress. You're braver than you look.")])
many("dialog.darkrealm.memory.abandon", [
 ("Me contaron que dejaste un encargo a medias. Las promesas rotas pesan, viajero.","I heard you left a task unfinished. Broken promises weigh heavy, traveler."),
 ("El Mago Errante va diciendo que abandonaste su encargo. La gente habla.","The Wandering Wizard says you abandoned his task. People talk."),
 ("Espero que esta vez termines lo que empiezas.","I hope this time you finish what you start.")])
many("dialog.darkrealm.memory.abandon_wizard", [
 ("Ah, eres tú. El que abandonó mi encargo. No lo he olvidado.","Ah, it's you. The one who abandoned my task. I haven't forgotten."),
 ("Te confié un encargo y lo dejaste tirado. Esta vez, cúmplelo.","I trusted you with a task and you dropped it. This time, see it through."),
 ("La magia recuerda las promesas rotas. Yo también.","Magic remembers broken promises. So do I.")])
many("dialog.darkrealm.memory.attacker", [
 ("Te vi levantar la mano contra los nuestros. No te quito el ojo de encima.","I saw you raise your hand against our people. I'm keeping my eye on you."),
 ("Los guardias hablan de ti. Y no para bien.","The guards talk about you. And not kindly."),
 ("Mantén las manos quietas aquí, forastero.","Keep your hands still around here, stranger.")])
many("dialog.darkrealm.memory.defender", [
 ("¡Tú defendiste el reino cuando vinieron los magos esqueleto!","You defended the kingdom when the skeleton mages came!"),
 ("Gracias a ti, las murallas siguen en pie.","Thanks to you, the walls still stand."),
 ("Vi cómo luchabas contra la invasión. Peleas como diez caballeros.","I saw you fight the invasion. You fight like ten knights.")])
many("dialog.darkrealm.memory.renown", [
 ("%s, el que nunca rechaza un encargo. Tu fama te precede.","%s, the one who never refuses a task. Your fame precedes you."),
 ("El Mago Errante dice que eres su mejor aliado, %s.","The Wandering Wizard says you're his best ally, %s."),
 ("Hasta en la corte se habla de tus hazañas, %s.","Even at court they speak of your deeds, %s.")])

# ---------------- Saludos y críticas (NPC se acerca) ----------------
G = {"king":[("Acércate, %s. Un rey también necesita hablar con gente de verdad.","Come closer, %s. A king also needs to speak with real people."),
             ("%s. Mis caballeros dicen que eres de fiar. Espero que tengan razón.","%s. My knights say you can be trusted. I hope they're right."),
             ("Bienvenido a mis tierras, %s. Mantén la espada envainada y serás mi huésped.","Welcome to my lands, %s. Keep your sword sheathed and you'll be my guest.")],
     "queen":[("¡%s! Pareces cansado. ¿Has comido algo hoy?","%s! You look tired. Have you eaten anything today?"),
              ("Qué alegría ver una cara nueva, %s.","What a joy to see a new face, %s."),
              ("%s, ven. Cuéntame qué hay más allá de las murallas.","%s, come. Tell me what lies beyond the walls.")],
     "princess":[("¡Hola, %s! ¿Me traes historias de dragones?","Hello, %s! Did you bring me dragon stories?"),
                 ("¡%s! Te estaba esperando. Bueno... a cualquiera, pero tú sirves.","%s! I was waiting for you. Well... for anyone, but you'll do."),
                 ("Tienes cara de aventura, %s. ¡Llévame contigo algún día!","You have an adventurer's face, %s. Take me with you someday!")],
     "prince":[("¡Eh, %s! ¿Me enseñas a pelear como tú?","Hey, %s! Will you teach me to fight like you?"),
               ("%s, ¿cuántos monstruos has matado hoy? Yo voy por tres. Ratas cuentan.","%s, how many monsters have you killed today? I'm at three. Rats count."),
               ("Buena espada, %s. La mía será mejor.","Nice sword, %s. Mine will be better.")],
     "knight":[("Alto ahí, %s. ...Bien, puedes pasar.","Halt, %s. ...Fine, you may pass."),
               ("Saludos, %s. Mantén los ojos abiertos.","Greetings, %s. Keep your eyes open."),
               ("%s. El reino agradece cada espada amiga.","%s. The kingdom welcomes every friendly blade.")],
     "wizard":[("¡%s! Justo pensaba en alguien con tu... talento.","%s! I was just thinking of someone with your... talent."),
               ("Ah, %s. Huelo una oportunidad. Agáchate y te cuento.","Ah, %s. I smell an opportunity. Crouch and I'll tell you."),
               ("Las estrellas me dijeron que vendrías, %s. Mentira, pero queda bien.","The stars told me you'd come, %s. A lie, but it sounds nice.")]}
for role, lines in G.items(): many(f"dialog.darkrealm.greet.{role}", lines)
many("dialog.darkrealm.greet.hero", [
 ("¡Es %s! ¡Abran paso al héroe del reino!","It's %s! Make way for the hero of the kingdom!"),
 ("%s, tu nombre se dice en voz baja y con respeto por todo el reino.","%s, your name is spoken softly and with respect across the kingdom."),
 ("Me honra que te detengas a hablar conmigo, %s.","I'm honored that you stop to speak with me, %s."),
 ("¡%s! Los niños quieren ser como tú. No los decepciones.","%s! The children want to be like you. Don't disappoint them.")])
many("dialog.darkrealm.critic.no_armor", [
 ("¿Sin armadura? ¿En estas tierras? Admiro tu fe... o tu estupidez.","No armor? In these lands? I admire your faith... or your stupidity."),
 ("Ponte algo de hierro encima antes de que la noche te ponga tierra encima.","Put some iron on before the night puts dirt on you."),
 ("Vas desnudo como un aldeano. Así no durarás ni una luna.","You walk around bare as a villager. You won't last a single moon.")])
many("dialog.darkrealm.critic.wounded", [
 ("Estás sangrando. Siéntate un momento antes de caer muerto en mi patio.","You're bleeding. Sit a moment before you drop dead in my courtyard."),
 ("Tienes un aspecto horrible. Come algo, por favor.","You look awful. Eat something, please.")])
many("dialog.darkrealm.critic.stench", [
 ("¿Eso es carne podrida lo que llevas? El olor llega hasta la torre.","Is that rotten flesh you're carrying? The smell reaches the tower."),
 ("Hueles a cripta, forastero. Y no es un cumplido.","You smell like a crypt, stranger. And that's no compliment.")])
many("dialog.darkrealm.critic.weapon", [
 ("Envaina esa arma en presencia de la nobleza.","Sheathe that weapon in the presence of nobility."),
 ("Mucho acero en la mano para alguien que dice venir en paz.","A lot of steel in hand for someone who claims to come in peace.")])
many("dialog.darkrealm.critic.night", [
 ("¿Paseando de noche? O eres muy valiente o muy tonto.","Walking around at night? You're either very brave or very foolish."),
 ("Las personas decentes duermen a estas horas. Las otras... bueno, aquí estás.","Decent people sleep at this hour. The others... well, here you are.")])
many("dialog.darkrealm.critic.generic", [
 ("Otro aventurero. Seguro que vienes a llevarte algo.","Another adventurer. I bet you came to take something."),
 ("Tus botas están llenas de barro. ¿Ni siquiera las limpias antes de entrar?","Your boots are full of mud. Don't you even clean them before coming in?"),
 ("He visto mendigos con mejor porte que tú.","I've seen beggars with better bearing than you."),
 ("No me mires así. Solo digo lo que todos piensan.","Don't look at me like that. I only say what everyone thinks.")])
many("dialog.darkrealm.critic.bad_rep", [
 ("Tú otra vez. La gente como tú trae desgracias al reino.","You again. People like you bring misfortune to the kingdom."),
 ("Ni promesas cumplidas ni manos limpias. ¿Qué buscas aquí?","Neither promises kept nor clean hands. What are you looking for here?"),
 ("Los guardias me dijeron que no me acercara a ti. Ahora entiendo por qué.","The guards told me not to go near you. Now I understand why.")])
many("dialog.darkrealm.thanks", [
 ("¡Gracias, %s! Ese monstruo iba a por mí. No lo olvidaré.","Thank you, %s! That monster was after me. I won't forget it."),
 ("Me has salvado, %s. Te debo la vida.","You saved me, %s. I owe you my life."),
 ("¡%s! Llegaste justo a tiempo. Lo recordaré siempre.","%s! You arrived just in time. I'll always remember it.")])
add("dialog.darkrealm.overheard","[Murmullos] ","[Whispers] ")

# ---------------- Princesa: flor azul ----------------
many("dialog.darkrealm.princess.flower_ask", [
 ("¿Sabes? En la montaña crece una flor azul... una orquídea, o un aciano. ¿Me traerías una? Nunca me dejan salir a buscarla.","You know? A blue flower grows on the mountain... an orchid, or a cornflower. Would you bring me one? They never let me go look for it."),
 ("Tengo un deseo pequeño: una flor azul. Dicen que el azul es el color de lo que todavía no se ha perdido.","I have a small wish: a blue flower. They say blue is the color of what hasn't been lost yet.")])
many("dialog.darkrealm.princess.flower_thanks", [
 ("Una flor azul... para mí. Mi madre decía que las flores son la forma que tiene la tierra de decir que todavía tiene esperanza. Ahora te creo a ti también.","A blue flower... for me. My mother said flowers are the earth's way of saying it still has hope. Now I believe you too."),
 ("Todos en el castillo me traen oro, seda, joyas... y nadie me había traído algo vivo. Gracias por recordar que sigo viva yo también.","Everyone in the castle brings me gold, silk, jewels... and nobody had ever brought me something alive. Thank you for reminding me that I'm alive too."),
 ("Se marchitará en unos días, lo sé. Pero lo que se siente al recibirla no se marchita nunca. Eso es lo que guardaré.","It will wither in a few days, I know. But what it feels like to receive it never withers. That's what I'll keep."),
 ("Dicen que este reino está maldito. Pero si en tierras malditas todavía crecen flores azules... entonces nada está perdido del todo. Toma, te escribí algo.","They say this kingdom is cursed. But if blue flowers still grow in cursed lands... then nothing is completely lost. Here, I wrote you something.")])
many("dialog.darkrealm.princess.flower_again", [
 ("Aún guardo tu flor entre las páginas de mi libro favorito.","I still keep your flower between the pages of my favorite book."),
 ("No necesito otra flor, de verdad. La primera sigue conmigo.","I don't need another flower, truly. The first one is still with me.")])
add("quest.darkrealm.princess.hint","[Misión] Lleva una flor azul (Orquídea azul o Aciano) a la Princesa y haz clic derecho con ella en la mano.","[Quest] Bring a blue flower (Blue Orchid or Cornflower) to the Princess and right-click her while holding it.")
add("book.darkrealm.letter.title","Carta de la Princesa","The Princess's Letter")
add("book.darkrealm.letter.author","La Princesa","The Princess")
add("book.darkrealm.letter.p0","A quien me trajo una flor azul:\n\nDesde mi ventana he visto caer la nieve, la ceniza y la luna roja. Había empezado a creer que el mundo solo sabía romperse.","To the one who brought me a blue flower:\n\nFrom my window I have watched snow, ash and the red moon fall. I had begun to believe the world only knew how to break.")
add("book.darkrealm.letter.p1","Entonces llegaste tú, con las manos llenas de barro y una flor intacta. Me hiciste pensar que la valentía no siempre es una espada; a veces es cuidar algo pequeño en medio de la tormenta.","Then you came, hands covered in mud and holding an unbroken flower. You made me think that courage isn't always a sword; sometimes it's protecting something small in the middle of the storm.")
add("book.darkrealm.letter.p2","Si alguna vez la oscuridad te pesa, recuerda que en un castillo de piedra hay alguien que guarda una flor azul por ti.\n\nCon cariño,\nla Princesa","If the darkness ever weighs on you, remember that in a stone castle someone keeps a blue flower for you.\n\nWith love,\nthe Princess")

# ---------------- Mago Errante / misiones ----------------
many("dialog.darkrealm.wizard.quest_intro", [
 ("Tengo un trabajo para ti. Bien pagado, poco honesto... digo, muy honesto.","I have a job for you. Well paid, barely honest... I mean, very honest."),
 ("Mis estudios necesitan ayuda de alguien con brazos fuertes y pocas preguntas.","My studies need help from someone with strong arms and few questions."),
 ("Escucha con atención, aventurero. No repetiré el conjuro... digo, el encargo.","Listen carefully, adventurer. I won't repeat the spell... I mean, the task.")])
many("dialog.darkrealm.wizard.thanks", [
 ("¡Espléndido! Sabía que podía contar contigo. Toma, te lo has ganado.","Splendid! I knew I could count on you. Here, you've earned it."),
 ("Trabajo impecable. Recordaré esto la próxima vez que suba los precios.","Flawless work. I'll remember this next time I raise my prices."),
 ("Las estrellas tenían razón contigo. Aquí tienes tu recompensa.","The stars were right about you. Here is your reward.")])
add("dialog.darkrealm.wizard.hint","(Agáchate + clic derecho sobre mí para pedir un encargo.)","(Crouch + right-click me to ask for a task.)")
add("quest.darkrealm.header","— Encargo del Mago Errante —","— The Wandering Wizard's Task —")
add("quest.darkrealm.accept","[Aceptar]","[Accept]")
add("quest.darkrealm.accept.hover","Aceptar este encargo","Accept this task")
add("quest.darkrealm.reroll","[Otro encargo]","[Another task]")
add("quest.darkrealm.reroll.hover","Pedir un encargo distinto","Ask for a different task")
add("quest.darkrealm.abandon","[Abandonar]","[Abandon]")
add("quest.darkrealm.abandon.hover","Abandonar el encargo (la gente lo recordará)","Abandon the task (people will remember)")
add("quest.darkrealm.reward_tier.1","Recompensa: buena","Reward: good")
add("quest.darkrealm.reward_tier.2","Recompensa: muy buena","Reward: very good")
add("quest.darkrealm.reward_tier.3","Recompensa: excelente","Reward: excellent")
add("quest.darkrealm.reward_tier.4","Recompensa: legendaria","Reward: legendary")
add("quest.darkrealm.accepted","Encargo aceptado: %s","Task accepted: %s")
add("quest.darkrealm.progress","%s  %s/%s","%s  %s/%s")
add("quest.darkrealm.complete","¡Encargo cumplido! Vuelve con un Mago Errante para cobrar tu recompensa.","Task complete! Return to a Wandering Wizard to claim your reward.")
add("quest.darkrealm.turned_in","Has recibido la recompensa del Mago Errante.","You received the Wandering Wizard's reward.")
add("quest.darkrealm.abandoned","Has abandonado el encargo. El reino lo recordará...","You abandoned the task. The kingdom will remember...")
add("quest.darkrealm.none","No tienes ningún encargo activo.","You have no active task.")
add("quest.darkrealm.no_offer","Primero habla con un Mago Errante (agáchate + clic derecho).","First talk to a Wandering Wizard (crouch + right-click).")
add("quest.darkrealm.already","Ya tienes un encargo: %s","You already have a task: %s")
add("quest.darkrealm.status","Encargo actual: %s  (%s/%s)","Current task: %s  (%s/%s)")
add("quest.darkrealm.missing","Aún no tienes lo necesario para este encargo.","You don't have what this task needs yet.")
Q = {
 "zombies":("Elimina %s zombis","Slay %s zombies"),"skeletons":("Elimina %s esqueletos","Slay %s skeletons"),
 "spiders":("Elimina %s arañas","Slay %s spiders"),"creepers":("Elimina %s creepers","Slay %s creepers"),
 "dark_skeletons":("Elimina %s Esqueletos Oscuros","Slay %s Dark Skeletons"),"dark_knights":("Derrota a %s Caballeros Oscuros","Defeat %s Dark Knights"),
 "frozen_zombies":("Destruye %s Zombis Congelados","Destroy %s Frozen Zombies"),"endermen":("Elimina %s endermen","Slay %s endermen"),
 "witches":("Elimina %s brujas","Slay %s witches"),"dark_wizards":("Derrota a %s Magos Malignos","Defeat %s Dark Wizards"),
 "skeleton_mages":("Derrota a %s Magos Esqueleto","Defeat %s Skeleton Mages"),"frost_king":("Derrota al Rey Helado en su castillo de hielo","Defeat the Frost King in his ice castle"),
 "amethyst":("Tráeme %s fragmentos de amatista","Bring me %s amethyst shards"),"blaze_rods":("Tráeme %s varas de blaze","Bring me %s blaze rods"),
 "phantom_membranes":("Tráeme %s membranas de phantom","Bring me %s phantom membranes"),"frost_shards":("Tráeme %s Esquirlas de Escarcha","Bring me %s Frost Shards"),
 "nautilus":("Tráeme %s caparazones de nautilo","Bring me %s nautilus shells"),"ghast_tears":("Tráeme %s lágrimas de ghast","Bring me %s ghast tears"),
 "echo_shards":("Tráeme %s fragmentos de eco","Bring me %s echo shards"),"wither_skull":("Tráeme %s cráneo de esqueleto wither","Bring me %s wither skeleton skull"),
 "frost_heart":("Tráeme el Corazón del Rey Helado","Bring me the Heart of the Frost King"),
 "find_ice_castle":("Encuentra las Ruinas del Castillo de Hielo","Find the Ruins of the Ice Castle"),
 "find_dark_castle":("Encuentra la Fortaleza del Caballero Caído","Find the Fortress of the Fallen Knight"),
 "find_dark_chapel":("Encuentra una Capilla Profanada","Find a Desecrated Chapel"),
 "find_ruined_fort":("Encuentra un Fuerte en Ruinas","Find a Ruined Fort")}
for k,(es,en) in Q.items(): add("quest.darkrealm.q."+k, es, en)

# ---------------- Rey Helado ----------------
add("boss.darkrealm.frost_king.line.0","¿Quién se atreve a pisar la nieve de mi reino...?","Who dares to tread upon the snow of my kingdom...?")
add("boss.darkrealm.frost_king.line.1","Hace mil inviernos que nadie escucha latir un corazón en este salón. El tuyo suena... cálido. Insoportable.","For a thousand winters no heartbeat has echoed in this hall. Yours sounds... warm. Unbearable.")
add("boss.darkrealm.frost_king.line.2","Yo fui rey de hombres. Ahora soy rey del silencio. Y el silencio no admite visitas.","I was a king of men. Now I am king of silence. And silence does not receive visitors.")
add("boss.darkrealm.frost_king.line.3","¡LEVANTAOS, SIERVOS DE LA ESCARCHA! ¡Que su calor alimente nuestro invierno eterno!","RISE, SERVANTS OF THE FROST! Let their warmth feed our eternal winter!")
add("boss.darkrealm.frost_king.title","EL REY HELADO","THE FROST KING")
add("boss.darkrealm.frost_king.subtitle","Señor del Invierno Eterno","Lord of the Eternal Winter")
add("boss.darkrealm.frost_king.enrage","¡BASTA! ¡Sentid el aliento del invierno que se tragó mi reino!","ENOUGH! Feel the breath of the winter that swallowed my kingdom!")
add("boss.darkrealm.frost_king.death","Por fin... siento... el sol...","At last... I feel... the sun...")
add("boss.darkrealm.frost_king.slain","¡%s ha derrotado al Rey Helado! El invierno eterno se resquebraja.","%s has defeated the Frost King! The eternal winter cracks.")
add("boss.darkrealm.frost_king.slain_anon","El Rey Helado ha caído. El invierno eterno se resquebraja.","The Frost King has fallen. The eternal winter cracks.")

# ---------------- Invasiones ----------------
add("invasion.darkrealm.title","¡INVASIÓN!","INVASION!")
add("invasion.darkrealm.subtitle.kingdom","Los magos esqueleto asedian el reino","Skeleton mages besiege the kingdom")
add("invasion.darkrealm.subtitle.village","Los magos esqueleto asedian la aldea","Skeleton mages besiege the village")
add("invasion.darkrealm.bar","Invasión de las Sombras — Oleada %s/%s","Shadow Invasion — Wave %s/%s")
add("invasion.darkrealm.wave","La oleada %s emerge de las sombras...","Wave %s emerges from the shadows...")
add("invasion.darkrealm.victory","¡VICTORIA!","VICTORY!")
add("invasion.darkrealm.victory_sub","Has defendido a los habitantes","You defended the people")
add("invasion.darkrealm.retreat","Los invasores se desvanecen entre las sombras...","The invaders fade back into the shadows...")

# ---------------- Reputación ----------------
add("rep.darkrealm.header","— Lo que el reino recuerda de ti —","— What the kingdom remembers about you —")
add("rep.darkrealm.line","Reputación: %s | Encargos cumplidos: %s | Abandonados: %s | Personas ayudadas: %s | Invasiones repelidas: %s | Jefes derrotados: %s | Lugares descubiertos: %s",
    "Reputation: %s | Tasks done: %s | Abandoned: %s | People helped: %s | Invasions repelled: %s | Bosses slain: %s | Places discovered: %s")

# ---------- salida ----------
os.makedirs(OUT, exist_ok=True)
es = {k:v[0] for k,v in L.items()}; en = {k:v[1] for k,v in L.items()}
json.dump(es, open(os.path.join(OUT,'es_es.json'),'w',encoding='utf-8'), ensure_ascii=False, indent=1)
json.dump(en, open(os.path.join(OUT,'en_us.json'),'w',encoding='utf-8'), ensure_ascii=False, indent=1)
counts = {}
for k in L:
    m = re.match(r'^(dialog\.darkrealm\..+)\.(\d+)$', k)
    if m: counts[m.group(1)] = max(counts.get(m.group(1),0), int(m.group(2))+1)
entries = ",\n".join(f'            Map.entry("{p}", {n})' for p,n in sorted(counts.items()))
java = f'''package com.darkrealm.npc;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.RandomSource;

import java.util.Map;

/** GENERADO por tools/generar_lang.py: cuántas líneas hay de cada tipo de diálogo. */
public final class Lines {{
    private Lines() {{}}

    public static final Map<String, Integer> COUNTS = Map.ofEntries(
{entries}
    );

    public static int count(String prefix) {{
        return COUNTS.getOrDefault(prefix, 0);
    }}

    /** Devuelve una línea al azar del tipo indicado, por ejemplo "dialog.darkrealm.king.day". */
    public static MutableComponent random(String prefix, RandomSource rnd, Object... args) {{
        int n = Math.max(1, count(prefix));
        return Component.translatable(prefix + "." + rnd.nextInt(n), args);
    }}
}}
'''
os.makedirs(os.path.dirname(JAVA), exist_ok=True)
open(JAVA,'w',encoding='utf-8').write(java)
print(len(L), 'keys;', len(counts), 'line groups')

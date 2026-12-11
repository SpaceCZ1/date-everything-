package datealive;

import java.util.List;
import java.util.Map;

import static datealive.Route.*;

/**
 * The Spirits' stories (docs/45): new ones, not the anime's. Each is written for an Angel, so whoever holds that Angel's power
 * lives it under her own name, in her own personality (with an AI set up, she says her lines her own way). {name} is her name,
 * {you} yours, {puppet} the puppet a Zadkiel Spirit talks through, {twin} a Raphael Spirit's twin. Round 42 (docs/45) wrote
 * Sandalphon's, Zadkiel's and Camael's; round 43 (docs/46) Zafkiel's, Raphael's and Gabriel's; round 44 (docs/47) Haniel's,
 * Metatron's and Rasiel's.
 *
 * <p>Each story: five chapters (at 10, 30, 50, 70 and 90 affection), each a scene, a place or an item, and a choice or two.
 * The best answers add up to 16; 9 or more seals her, 0 or more keeps you friends, below that she leaves, and the betrayal in
 * the last chapter (or -6 and below) inverts her.
 */
public final class Routes {
    private Routes() {}

    /** Her story, by her Angel ("sandalphon"), or null if she has none yet. */
    public static Story of(String identity) {
        return identity == null ? null : switch (identity) {
            case "sandalphon" -> SANDALPHON;
            case "zadkiel" -> ZADKIEL;
            case "camael" -> CAMAEL;
            case "zafkiel" -> ZAFKIEL;
            case "raphael" -> RAPHAEL;
            case "gabriel" -> GABRIEL;
            case "haniel" -> HANIEL;
            case "metatron" -> METATRON;
            case "rasiel" -> RASIEL;
            default -> null;
        };
    }

    public static final List<Story> ALL;

    // =================================================================================================================
    // SANDALPHON: THE EMPTY THRONE
    // =================================================================================================================

    public static final Story SANDALPHON = new Story("sandalphon", "The Empty Throne",
            "She arrived in a spacequake with a sword in her hand, and the world has fought her ever since.",
            List.of(
                    new Chapter(1, "Why Does Everything Fight Me?", 10, List.of(
                            scene(List.of(said("{name} sits on a broken stone, her sword drawn, watching you."),
                                            her("You're the one who keeps coming back. Everyone else either runs or shoots."),
                                            her("Why does everything in this world fight me?")),
                                    option("Not everyone. I won't.", 2, "promise", her("...You said that. I'll remember that you said that.")),
                                    option("You did knock down half a forest when you arrived.", 0, null, her("That wasn't on purpose! The ground just... broke.")),
                                    option("Maybe this world doesn't want you.", -2, "cruel", her("Then I don't want it either."), said("Her grip on the sword tightens."))),
                            new Go(RoutePlace.VILLAGE, "Show me where people live. I want to see what I'm missing.", "a village"),
                            scene(List.of(said("{name} stops at the edge of the village and watches the villagers go about their day."),
                                            her("They're not afraid of each other."),
                                            her("Do you think they'd be afraid of me?").unless("cruel"),
                                            her("They'd run from me. You said so yourself.").when("cruel")),
                                    option("They'd get used to you. I did.", 2, null, her("You did, didn't you.")),
                                    option("Put the sword away first, maybe.", 1, "sword_away", her("Like this? It feels strange without it in my hand.")),
                                    option("Probably. You're a Spirit.", -1, null, her("Right. Of course.")))),
                            "She saw a village for the first time, with you."),
                    new Chapter(2, "Bread and Iron", 30, List.of(
                            scene(List.of(her("I watched the people in the village. They make food and give it to each other."),
                                    her("Nobody has ever given me anything."))),
                            new Bring("minecraft:bread", 3, "Will you show me? The brown soft thing they make.", "3 bread"),
                            scene(List.of(said("{name} takes the bread carefully, as if it might break, and bites into it."),
                                            her("It's warm. Is it always like this?")),
                                    option("Only when you share it.", 2, "shared", her("Then you have one too. Here.")),
                                    option("It's just bread.", 0, null, her("It's not just bread to me.")),
                                    option("Do you have to eat like that?", -1, null, her("Like what? Is this wrong too?"), said("She puts the bread down.")))),
                            "You gave her bread, and she shared it."),
                    new Chapter(3, "The Empty Throne", 50, List.of(
                            scene(List.of(her("Sometimes I dream of a throne. It's high up, everything is far below, and nobody is there."),
                                    her("Take me somewhere high. I want to see if it feels the same."))),
                            new Go(RoutePlace.MOUNTAIN_TOP, "Somewhere high. Higher than the trees.", "a mountain top, under the open sky"),
                            scene(List.of(said("The wind is strong up here. {name} stands at the edge and looks down for a long time."),
                                            her("It's the same. Everything is far away."),
                                            her("Is this what I am? Something that sits alone, up high?")),
                                    option("Then come down, and sit with me.", 3, "came_down", her("Down there is loud and confusing. But you're down there."), said("She sits down next to you.")),
                                    option("A throne is something to be proud of.", 0, "pride", her("Proud of being alone? I don't think I like that.")),
                                    option("A weapon doesn't need company.", -3, "weapon", her("...A weapon."), said("Her sword is in her hand before she calls it.")))),
                            "She told you about the empty throne in her dreams."),
                    new Chapter(4, "Something to Protect", 70, List.of(
                            scene(List.of(her("You called me a weapon. I keep thinking about it.").when("weapon"),
                                    her("Yesterday I almost hurt a villager. My sword moved before I did.").unless("weapon"),
                                    her("I don't want to only know how to cut things. Is there something that protects without cutting?"))),
                            new Bring("minecraft:shield", 1, "Bring me something that protects without cutting.", "a shield (craft one)"),
                            scene(List.of(said("{name} turns the shield over in her hands, then holds it the way you show her."),
                                            her("It doesn't break anything. It just stands in the way.")),
                                    option("That's what I want to be for you.", 3, "protector", her("Then I'll stand in the way for you, too.")),
                                    option("Your sword can do that too, if you choose.", 1, null, her("If I choose. I like that.")),
                                    option("You'll never need it. Nothing can hurt you.", -1, null, her("That's not what I'm scared of.")))),
                            "You gave her a shield, and she learned to hold it."),
                    new Chapter(5, "Where She Belongs", 90, List.of(
                            scene(List.of(her("I've decided something. But I want to look at the stars first. Will you come?"))),
                            new Go(RoutePlace.STARS, "Somewhere we can see the stars.", "under a clear night sky"),
                            scene(List.of(said("The night is clear. {name} lies back in the grass, her sword nowhere to be seen."),
                                            her("If I give you my power, will I still be me? Will I still have a place?")),
                                    option("Your place is next to me. Power or not.", 4, "place"),
                                    option("You'll be safer, and so will everyone else.", 1, null),
                                    option("I just want the power.", -5, "betrayal"))),
                            "You looked at the stars together, and she told you what she'd decided.")),
            Map.of(Ending.SEALED, List.of(her("Then it's decided. My place is here."), said("She takes your hand. Whenever you're ready, she's ready to be sealed.")),
                    Ending.FRIENDS, List.of(her("I believe you mean well. But I'm not ready to give it up. Not yet."), said("She smiles, a little sadly. You're still friends.")),
                    Ending.LEFT, List.of(her("I thought this world had one person in it who wasn't fighting me. I was wrong."), said("{name} rises into the night sky, and she is gone.")),
                    Ending.INVERTED, List.of(her("You too."), said("Her sword turns black in her hand."))),
            9, 0, -6, "betrayal");

    // =================================================================================================================
    // ZADKIEL: THAW
    // =================================================================================================================

    public static final Story ZADKIEL = new Story("zadkiel", "Thaw",
            "Snow follows her wherever she goes, so she lets a little puppet do her talking.",
            List.of(
                    new Chapter(1, "The Voice in the Puppet", 10, List.of(
                            scene(List.of(said("{name} hides halfway behind a tree. A little rabbit puppet sits on her hand."),
                                            puppet("Hey, hey! You're the one who keeps following us! {puppet} wants to know what you want!"),
                                            her("...{puppet}, don't be rude.")),
                                    option("I wanted to talk to you, {name}. Not just {puppet}.", 2, "her_voice", her("...To me?"), puppet("Ooh, she's blushing! {puppet} can see it!")),
                                    option("Hi, {puppet}. Nice to meet you.", 1, "puppet_friend", puppet("Finally, someone with manners!"), her("Thank you.")),
                                    option("Isn't talking through a puppet a bit childish?", -2, "mocked", said("{name} hides the puppet behind her back. Snow begins to fall."))),
                            new Go(RoutePlace.SNOW, "It's too warm here. Can we go somewhere cold? I'm scared I'll freeze things.", "somewhere covered in snow"),
                            scene(List.of(said("Snow crunches under your feet. For the first time, {name} looks at ease."),
                                            her("When I'm sad, it snows. When I cry, it rains. Everyone near me gets cold."),
                                            puppet("That's why {puppet} does the talking! So she doesn't get sad!")),
                                    option("Then I'll stay warm enough for both of us.", 2, null, her("That's a silly thing to say."), said("She's smiling.")),
                                    option("Cold doesn't bother me.", 1, null, puppet("A tough one! {puppet} approves.")),
                                    option("Maybe you should stay away from people.", -2, "away", her("...I know.")))),
                            "She showed you the snow, where she feels safe."),
                    new Chapter(2, "Warm Hands", 30, List.of(
                            scene(List.of(puppet("{puppet} has a mission for you!"), her("{puppet}!"),
                                    puppet("She wants to sit by something warm that won't go out when she's near. Tough one, huh?"))),
                            new Bring("minecraft:campfire", 1, "Is there something warm that wouldn't go out because of me?", "a campfire (craft one)"),
                            scene(List.of(said("You set the campfire down. Frost creeps over the logs, but the fire keeps burning."),
                                            her("It's not going out."), her("It's not going out!")),
                                    option("Some warm things are stronger than your cold.", 2, "stronger", her("...Like you?")),
                                    option("Told you.", 1, null, puppet("Show-off!")),
                                    option("Don't get too close, you'll put it out.", -1, null, her("Oh. Sorry."), said("She steps back from the fire.")))),
                            "You gave her a fire her cold couldn't put out."),
                    new Chapter(3, "The Rain That Won't Stop", 50, List.of(
                            scene(List.of(said("{name} hasn't spoken for a while. Grey clouds gather wherever she walks."),
                                    puppet("{puppet} can't cheer her up today."),
                                    her("Can we walk? Even if it rains?"))),
                            new Go(RoutePlace.RAIN, "Even if it rains, will you walk with me?", "out in the rain"),
                            scene(List.of(said("Rain falls around you both. {name}'s cheeks are wet, and not only from the rain."),
                                            her("I'm sorry. I can't make it stop. It always rains when I'm like this.")),
                                    option("Then I'll stand in the rain with you until it stops.", 3, "stayed", said("You stand together in the rain. After a while it softens to a drizzle.")),
                                    option("What made you sad?", 1, "asked", her("Being alone, I think. Even with {puppet}.")),
                                    option("Just stop crying, then.", -3, "hard", said("The rain turns to sleet. {name} turns away.")))),
                            "You walked with her in the rain."),
                    new Chapter(4, "A Missing Friend", 70, List.of(
                            scene(List.of(said("{name} is searching the grass. Her hand is empty."),
                                    her("{puppet} is gone. I put {puppet} down for one moment, and..."),
                                    her("I can't talk to anyone without {puppet}."))),
                            new Bring("minecraft:white_wool", 2, "Could we make a new one? I don't know how.", "2 white wool"),
                            new Bring("minecraft:string", 2, "And something to sew it with.", "2 string"),
                            scene(List.of(said("Together you stitch a lopsided little rabbit. It isn't {puppet}, but it's close."),
                                            her("...Hello?"),
                                            said("She hasn't put it on her hand. She's looking at you.")),
                                    option("You just talked to me without it.", 3, "own_voice", her("I did. I did, didn't I?")),
                                    option("It's {puppet}'s little sister.", 2, null, her("Then she needs a name too."), said("She laughs.")),
                                    option("Now you can hide again.", -2, null, her("...Yes. I can hide again.")))),
                            "You made a new puppet together, and she spoke without it."),
                    new Chapter(5, "Spring", 90, List.of(
                            scene(List.of(her("The snow has been melting wherever I go. I don't know what that means."),
                                    her("Will you take me somewhere with flowers?"))),
                            new Go(RoutePlace.FLOWER_FIELD, "Somewhere with flowers. Lots of them.", "a field full of flowers"),
                            scene(List.of(said("Flowers sway around you. For the first time, nothing near {name} is frozen."),
                                            her("If you take my power, there won't be any more snow. Will I still be me?")),
                                    option("You'll be you. The one who talked to me in her own voice.", 4, "self"),
                                    option("You won't have to be afraid of hurting anyone.", 1, null),
                                    option("Who cares, as long as the cold is gone.", -5, "betrayal"))),
                            "You took her to the flowers in spring.")),
            Map.of(Ending.SEALED, List.of(her("Then please. I'm ready."), said("{name} holds out her hand, without a puppet on it. Whenever you're ready, she's ready to be sealed.")),
                    Ending.FRIENDS, List.of(her("I want to. I really do. But I'm still scared."), said("The snow stays, light and gentle. You're still friends.")),
                    Ending.LEFT, List.of(her("I thought you were the warm thing."), said("A cold wind sweeps through the flowers, and {name} is gone.")),
                    Ending.INVERTED, List.of(said("The flowers freeze and shatter. {name}'s eyes have gone dark."))),
            9, 0, -6, "betrayal");

    // =================================================================================================================
    // CAMAEL: EMBERS
    // =================================================================================================================

    public static final Story CAMAEL = new Story("camael", "Embers",
            "Things burn when she's angry, so she makes sure she's always the one in charge.",
            List.of(
                    new Chapter(1, "Orders", 10, List.of(
                            scene(List.of(said("{name} stands with her arms crossed. Small flames flicker at her fingertips."),
                                            her("You. You've been underfoot for days. State your business.")),
                                    option("I'm here because I like being around you.", 2, "honest", her("That's not a proper answer."), said("Her ears go red.")),
                                    option("Reporting for duty, Commander.", 1, "salute", her("Hmph. At least you know your place.")),
                                    option("I'm here to put your fire out.", -2, "douse", said("The flames on her fingers flare up."), her("Try it."))),
                            new Go(RoutePlace.WATERSIDE, "Fine. Escort me somewhere I can't set anything on fire.", "somewhere by the water"),
                            scene(List.of(said("{name} sits at the water's edge and trails her fingers in it. Steam rises."),
                                            her("Wherever I go, things burn when I'm angry. So I make sure I'm in charge."),
                                            her("Nobody argues with the one in charge.")),
                                    option("You don't have to be in charge with me.", 2, null, her("Somebody has to be.")),
                                    option("You're good at it.", 1, null, her("Obviously.")),
                                    option("So you're bossy because you're scared.", -1, null, her("Say that again and you'll be the one on fire.")))),
                            "She let you escort her to the water."),
                    new Chapter(2, "Sweet Things", 30, List.of(
                            scene(List.of(her("I'm assigning you a task. Don't ask why."),
                                    her("Bring me something sweet. It's for morale. Not for me."))),
                            new Bring("minecraft:cookie", 4, "Something sweet. For morale.", "4 cookies"),
                            scene(List.of(said("{name} eats the first cookie in one bite, then catches you looking."),
                                            her("This is for morale. My morale. That's allowed.")),
                                    option("You're allowed to like sweet things, you know.", 2, "sweet", her("...I am, aren't I."), said("She eats the next one slowly.")),
                                    option("Save some for the troops.", 1, null, her("Request denied.")),
                                    option("Commanders don't eat cookies.", -1, null, her("This one does.")))),
                            "You brought her cookies. For morale."),
                    new Chapter(3, "Where Fire Belongs", 50, List.of(
                            scene(List.of(her("I want to see a place where fire is allowed. Where nobody would mind if I burned."),
                                    her("Take me to the Nether."))),
                            new Go(RoutePlace.NETHER, "Take me where fire belongs.", "the Nether"),
                            scene(List.of(said("Heat rolls over you. {name}'s flames burn freely here, and she doesn't hide them."),
                                            her("Here nobody gets hurt. Maybe this is where I belong.")),
                                    option("You belong where the people who care about you are.", 3, "belong", her("...People like you?")),
                                    option("It does suit you.", 0, null, her("It's very warm. And very empty.")),
                                    option("Maybe you should stay here.", -3, "exile", her("...Maybe I should."), said("She doesn't look at you on the way back.")))),
                            "She saw the Nether with you, and came back."),
                    new Chapter(4, "Ash and Seeds", 70, List.of(
                            scene(List.of(her("I burned a tree today. I didn't mean to."),
                                    her("Is it true that things grow back after a fire?"))),
                            new Bring("minecraft:oak_sapling", 1, "Show me. Bring me something that grows.", "an oak sapling"),
                            scene(List.of(said("You plant the sapling in the ash. {name} kneels beside it and keeps every spark away."),
                                            her("I'll watch over it. I'm good at watching over things.")),
                                    option("You protect things. You always have.", 3, "protects", her("...Nobody has ever said that to me.")),
                                    option("Try not to set it on fire.", 1, null, her("I said I'd watch over it!")),
                                    option("It'll probably burn eventually.", -2, null, her("Not while I'm here.")))),
                            "You planted a tree in the ash, and she watches over it."),
                    new Chapter(5, "Last Order", 90, List.of(
                            scene(List.of(her("I've made a decision. I want to tell you somewhere bright."),
                                    her("Take me somewhere high, in the evening, when the sun goes down."))),
                            new Go(RoutePlace.SUNSET_HIGH, "Somewhere high, as the sun goes down.", "somewhere high up, at sunset"),
                            scene(List.of(said("The sun sinks below the horizon. Its light and {name}'s flames are the same colour."),
                                            her("If I give you my fire, I won't be in charge of anything any more. Is that all right?")),
                                    option("You don't need to be in charge. You just need to be you.", 4, "herself"),
                                    option("I'll take good care of it.", 1, null),
                                    option("I'll be in charge now.", -5, "betrayal"))),
                            "You watched the sunset together, and she gave her last order.")),
            Map.of(Ending.SEALED, List.of(her("Then here's my last order: take care of me."), said("Whenever you're ready, she's ready to be sealed.")),
                    Ending.FRIENDS, List.of(her("Not yet. I'm not ready to let go of it."), said("You're still friends.")),
                    Ending.LEFT, List.of(her("I should have stayed where fire belongs."), said("She bursts into flame, and when it fades, she's gone.")),
                    Ending.INVERTED, List.of(said("Her flames turn black."))),
            9, 0, -6, "betrayal");

    // =================================================================================================================
    // ZAFKIEL: BORROWED TIME (docs/46)
    // =================================================================================================================

    public static final Story ZAFKIEL = new Story("zafkiel", "Borrowed Time",
            "Her great clock lets her turn time back, so she has never had to live with a moment she didn't like.",
            List.of(
                    new Chapter(1, "The Girl Who Counts", 10, List.of(
                            scene(List.of(said("{name} snaps a pocket watch shut as you arrive."),
                                            her("Three minutes and eleven seconds. That's how long you kept me waiting."),
                                            her("Don't worry. I could always give them back to myself.")),
                                    option("Then I'll make the next three minutes worth keeping.", 2, "worth", her("Bold. I'll be counting.")),
                                    option("Sorry. I didn't know we were meeting.", 1, null, her("We weren't. I just knew you'd come.")),
                                    option("Must be nice, never having to be on time.", -2, "jealous", said("She tucks the watch away without a word."))),
                            new Go(RoutePlace.MIDNIGHT, "Meet me when both hands point straight up. Outside, where I can see the sky.", "outside at midnight"),
                            scene(List.of(said("Midnight. {name} stands with her face to the stars, the clock's ticking soft behind her."),
                                            her("This is the only time of day I never turn back. Everything is still. Nothing can go wrong."),
                                            her("Do you know how many times I've lived today?").when("jealous"),
                                            her("I've lived some days a hundred times, trying to get them right.").unless("jealous")),
                                    option("What would make a day right?", 2, null, her("I'll tell you when I've had one.")),
                                    option("That sounds tiring.", 1, null, her("You have no idea.")),
                                    option("Teach me to do it too.", -2, "greedy", her("No. It isn't a toy."), said("The ticking stops for a moment.")))),
                            "You met her at midnight, the hour she never turns back."),
                    new Chapter(2, "A Clock That Keeps Its Own Time", 30, List.of(
                            scene(List.of(her("My clock answers to me. Every clock does, near me."),
                                    her("I want one that doesn't. One that just keeps going, whatever I do."))),
                            new Bring("minecraft:clock", 1, "Find me a clock that won't listen to me.", "a clock (craft one)"),
                            scene(List.of(said("{name} turns the little clock over in her hands. She frowns at it. It keeps ticking."),
                                            her("It won't go back. I'm trying, and it won't."),
                                            her("That should frighten me. Why doesn't it?")),
                                    option("Because some things are better going forward.", 2, "forward", her("...Maybe.")),
                                    option("It's just a clock.", 1, null, her("Nothing is just a clock to me.")),
                                    option("Break it, then, if it bothers you.", -1, null, said("She holds it tighter, and doesn't answer.")))),
                            "You gave her a clock that wouldn't obey her."),
                    new Chapter(3, "The Moment She Kept", 50, List.of(
                            scene(List.of(said("The clock behind {name} is ticking faster than usual."),
                                    her("Take me somewhere the sand runs on forever. I want to show you something."))),
                            new Go(RoutePlace.DESERT, "Somewhere with nothing but sand. Like the inside of an hourglass.", "a desert"),
                            scene(List.of(said("Dunes stretch in every direction. {name} draws a circle in the sand with her foot."),
                                            her("A long time ago I had one perfect afternoon. I went back to it again and again."),
                                            her("I wore it out. Now I can't remember why it was perfect.")),
                                    option("Then let's make new ones. Ones you don't have to go back to.", 3, "new_days", her("You make it sound easy.")),
                                    option("Maybe it was perfect because it ended.", 1, null, her("That's a cruel thought. It might be true.")),
                                    option("If I had your power, I'd do the same thing.", -3, "same", her("I know. That's what scares me about it.")))),
                            "In the desert she told you about the afternoon she wore out."),
                    new Chapter(4, "Things That Wilt", 70, List.of(
                            scene(List.of(her("I've never kept flowers. I'd only turn them back when they started to wilt."),
                                    her("I want to try. I want to watch something end, and let it."))),
                            new Bring("minecraft:poppy", 3, "Bring me flowers. Ones that won't last.", "3 poppies"),
                            scene(List.of(said("{name} puts the poppies in a jar by the window. Her hand drifts toward the clock, and stops."),
                                            her("They'll be gone in a few days. And I won't save them."),
                                            her("You'll still be here when they're gone, won't you?")),
                                    option("I'll be here. And I'll bring new ones.", 3, "new_flowers", her("Then I can bear it.")),
                                    option("For as long as I can be.", 2, null, her("That's an honest answer. I like it.")),
                                    option("You could always turn them back if it hurts.", -2, null, her("...You're right. I could.")))),
                            "You brought her flowers, and she let them wilt."),
                    new Chapter(5, "Tomorrow", 90, List.of(
                            scene(List.of(her("I haven't turned back a single day since you brought the poppies."),
                                    her("Watch the sun come up with me. I want a morning I'll only see once."))),
                            new Go(RoutePlace.SUNRISE, "The sunrise. Somewhere we can see it.", "outside at sunrise"),
                            scene(List.of(said("The sun rises. {name}'s clock is silent behind her, its hands still."),
                                            her("If I give you my power, I can never go back. Not even once. Is that really all right?")),
                                    option("We'll only go forward. Together.", 4, "forward_together"),
                                    option("You won't have to carry it anymore.", 1, null),
                                    option("Of course. Then I can turn back time whenever I want.", -5, "betrayal"))),
                            "You watched a sunrise she will never see again.")),
            Map.of(Ending.SEALED, List.of(her("Then this is the moment. I won't turn it back."), said("{name} holds out her hand. Whenever you're ready, she's ready to be sealed.")),
                    Ending.FRIENDS, List.of(her("Not yet. Let me keep a few more days just as they are."), said("The clock ticks quietly. You're still friends.")),
                    Ending.LEFT, List.of(her("I'll go back to before I met you. It will be as if this never happened."), said("The clock chimes once, and {name} is gone.")),
                    Ending.INVERTED, List.of(her("So that's what you wanted. My time."), said("The clock's hands spin backwards, faster and faster, and her eyes go dark."))),
            9, 0, -6, "betrayal");

    // =================================================================================================================
    // RAPHAEL: TWO WINDS (docs/46)
    // =================================================================================================================

    public static final Story RAPHAEL = new Story("raphael", "Two Winds",
            "She and her twin sister have never been apart for a single day, and the wind follows them both.",
            List.of(
                    new Chapter(1, "A Race", 10, List.of(
                            scene(List.of(said("Two girls stand back to back, arguing. The wind circles them like a third voice."),
                                            twin("You! You'll judge. Who's faster, me or {name}?"),
                                            her("Obviously me. Say it's me.")),
                                    option("I'll watch you race, and then decide.", 2, "fair", twin("Fair! Annoyingly fair."), her("Fine. Watch closely.")),
                                    option("You both look fast to me.", 1, null, her("That's not an answer!"), twin("It's a coward's answer.")),
                                    option("{twin} looks faster.", -2, "picked_twin", twin("Ha!"), said("{name} goes quiet. The wind drops."))),
                            new Go(RoutePlace.BEACH, "Somewhere open, where the wind can really run!", "a beach"),
                            scene(List.of(said("The race kicks up a storm of sand. They cross your line at exactly the same moment."),
                                            her("A draw. Again. It's always a draw."),
                                            twin("Because we're the same wind, silly.")),
                                    option("Then you're both winners.", 2, null, her("That's what you'd say."), twin("I like it, though.")),
                                    option("Want to race again?", 1, null, twin("Always!")),
                                    option("Then what's the point of racing?", -2, "pointless", her("...There isn't one, I suppose.")))),
                            "You judged their race on the beach. It was a draw."),
                    new Chapter(2, "Kites", 30, List.of(
                            scene(List.of(twin("We saw kids in a village flying paper birds on strings."),
                                    her("We want one. No, two. One each."),
                                    twin("Obviously two."))),
                            new Bring("minecraft:paper", 3, "Paper for the wings. Lots of paper.", "3 paper"),
                            new Bring("minecraft:string", 2, "And string, so they don't fly off without us.", "2 string"),
                            scene(List.of(said("Two kites climb into the sky, tangling, untangling, never more than a breath apart."),
                                            her("Look! They fly just like we do."),
                                            twin("Mine's higher."), her("It is not.")),
                                    option("They're tied together. Neither can fall.", 2, "tied", her("...That's nice."), twin("That's very nice.")),
                                    option("{twin}'s is higher.", 1, null, her("Traitor!"), said("But she's laughing.")),
                                    option("Kites are for children.", -1, null, said("The wind dips, and both kites sag.")))),
                            "You made them two kites, tied to each other."),
                    new Chapter(3, "The Storm", 50, List.of(
                            scene(List.of(said("Only {name} comes to meet you. The sky behind her is black."),
                                    her("{twin} and I had a fight. A real one."),
                                    her("When we fight, the sky fights too. Will you come out in it with me?"))),
                            new Go(RoutePlace.THUNDER, "Come out in the storm. I don't want to be in it alone.", "out in a thunderstorm"),
                            scene(List.of(said("Thunder rolls. Somewhere out in the storm, {twin} is crying too."),
                                            her("She said that one day one of us will be sealed, and the other will be left behind."),
                                            her("I said she was being stupid. But I'm scared she's right.")),
                                    option("Then we find a way where nobody's left behind.", 3, "nobody_left", her("Is there one?")),
                                    option("Go find her. Say you're sorry.", 1, null, her("She should say sorry first."), said("But she's already looking for her.")),
                                    option("One of you will have to be first.", -3, "first", said("Lightning strikes close by. {name} flinches away from you.")))),
                            "You stood with her in the storm the day the twins fought."),
                    new Chapter(4, "Apart", 70, List.of(
                            scene(List.of(twin("I came alone today. {name} doesn't know."),
                                    twin("If you have to choose one of us, choose her. I'll go somewhere far away."),
                                    twin("But first, I want to leave her something to remember me by."))),
                            new Bring("minecraft:feather", 2, "Two feathers. One for each of us. She'll understand.", "2 feathers"),
                            scene(List.of(said("{twin} ties the two feathers together with a thread of wind. Then {name} arrives, out of breath."),
                                            her("You were going to leave? Without me?"),
                                            twin("It's for you. I thought it was for you.")),
                                    option("Nobody is leaving. I'm not choosing between you.", 3, "both", said("The twins look at each other. The wind goes soft.")),
                                    option("Talk to each other. Not to me.", 2, null, twin("...Sorry."), her("Idiot. Me too.")),
                                    option("It might be easier if one of you did go.", -2, null, said("Both of them turn away from you.")))),
                            "{twin} tried to leave so you could choose her sister. You didn't let her."),
                    new Chapter(5, "One Wind", 90, List.of(
                            scene(List.of(her("We've decided something together. For once."),
                                    twin("Take us somewhere high. Where the wind is strongest."))),
                            new Go(RoutePlace.MOUNTAIN_TOP, "Higher. Where the wind never stops.", "a mountain top, under the open sky"),
                            scene(List.of(said("The wind roars over the peak. {name} and {twin} hold hands."),
                                            her("Our power is one power. If you take it, you take us both. Or neither."),
                                            twin("So? Which is it?")),
                                    option("Both of you. Always both.", 4, "always_both"),
                                    option("Whatever keeps you two together.", 1, null),
                                    option("Honestly, I only need one of you.", -5, "betrayal"))),
                            "On the mountain top they gave you their answer together.")),
            Map.of(Ending.SEALED, List.of(her("Then it's both."), twin("Always both."), said("Two hands reach for yours at once. Whenever you're ready, they're ready to be sealed.")),
                    Ending.FRIENDS, List.of(twin("We're not ready yet."), her("Not yet. But stay close, all right?"), said("The wind settles. You're still friends.")),
                    Ending.LEFT, List.of(her("Come on, {twin}. We don't need anyone else."), said("A gale tears across the mountain, and they are gone.")),
                    Ending.INVERTED, List.of(twin("{name}? {name}, your eyes..."), said("The wind howls black. {twin}'s voice is lost in it."))),
            9, 0, -6, "betrayal");

    // =================================================================================================================
    // GABRIEL: ENCORE (docs/46)
    // =================================================================================================================

    public static final Story GABRIEL = new Story("gabriel", "Encore",
            "When she sings, everyone who hears her adores her, so she has never known if anyone really does.",
            List.of(
                    new Chapter(1, "The Audience", 10, List.of(
                            scene(List.of(said("{name} finishes a song. Somewhere nearby, every bird has gone silent to listen."),
                                            her("Did you like it?"),
                                            her("No, wait. Don't answer. Everyone likes it. That's the problem.")),
                                    option("Then I'll tell you what I liked besides the song.", 2, "besides", her("...Besides the song? Go on, then.")),
                                    option("It was beautiful.", 1, null, her("They all say that.")),
                                    option("Sing it again!", -2, "more", said("She smiles the smile she gives to crowds."))),
                            new Go(RoutePlace.VILLAGE, "Come to a village with me. I want to watch people when I'm not singing.", "a village"),
                            scene(List.of(said("Villagers go about their day. Nobody turns to look at {name}. She looks relieved."),
                                            her("If I sang now, they'd all stop. Every one of them."),
                                            her("I wouldn't know if any of them meant it.")),
                                    option("I'd know. I'd tell you.", 2, null, her("Would you? Even if it was bad?")),
                                    option("Then don't sing. Just walk with me.", 1, null, her("...All right.")),
                                    option("Who cares if they mean it? They still adore you.", -2, "adore", her("I care.")))),
                            "You walked through a village together, and she didn't sing."),
                    new Chapter(2, "A Song Without Power", 30, List.of(
                            scene(List.of(her("I want to make music that doesn't come from me. Music that can't make anyone love it."),
                                    her("Just a sound. Is there something like that?"))),
                            new Bring("minecraft:note_block", 1, "Something that makes a sound by itself. Plain, with no magic in it.", "a note block (craft one)"),
                            scene(List.of(said("{name} taps the note block. A single plain note. She taps it again, a little higher."),
                                            her("It's a bit out of tune. Isn't it?"),
                                            her("Tell me the truth.")),
                                    option("It is. Want to fix it together?", 2, "truth", her("Yes. Yes, I do.")),
                                    option("It's nice.", 1, null, her("You're being kind.")),
                                    option("It's nothing next to your voice.", -1, null, her("That's what I was afraid you'd say.")))),
                            "You gave her a note block, and told her it was out of tune."),
                    new Chapter(3, "Somewhere Quiet", 50, List.of(
                            scene(List.of(said("{name} looks tired. Her voice is barely more than a whisper."),
                                    her("Everyone wants a song. Every day, everywhere I go. Take me somewhere quiet?"))),
                            new Go(RoutePlace.FOREST, "Somewhere with trees. Where nobody will ask me to sing.", "a forest"),
                            scene(List.of(said("Leaves rustle overhead. For a long time, neither of you says anything."),
                                            her("This is nice. Is it all right if I don't talk?"),
                                            her("I always feel I have to be something for people.")),
                                    option("You don't have to be anything with me.", 3, "nothing", said("She leans her head on your shoulder.")),
                                    option("Rest. I'll keep watch.", 1, null, her("Thank you.")),
                                    option("One song wouldn't hurt, would it?", -3, "asked_song", said("She gets up without a word.")))),
                            "You sat with her in a quiet forest, and she didn't have to sing."),
                    new Chapter(4, "Her Own Voice", 70, List.of(
                            scene(List.of(her("I wrote a song. Not with my power. Just me."),
                                    her("I want to play it on something, not sing it. So that it's only the song."))),
                            new Bring("minecraft:jukebox", 1, "Something that can play a song back. Without me in it.", "a jukebox (craft one)"),
                            scene(List.of(said("{name} plays her song on the jukebox. It's simple and a little clumsy, and it's hers."),
                                            her("Well? Honestly?"),
                                            said("She's watching your face, not the jukebox.")),
                                    option("It's yours. That's why I love it.", 3, "hers", her("...You love it?")),
                                    option("The middle part drags. The rest is great.", 2, null, her("It does drag! I knew it!"), said("She laughs.")),
                                    option("Your real voice would make it better.", -2, null, her("Would it.")))),
                            "She played you a song she wrote without her power."),
                    new Chapter(5, "Encore", 90, List.of(
                            scene(List.of(her("One last thing. I want to sing for you. Just you. No crowd."),
                                    her("Under the stars, where it's only us."))),
                            new Go(RoutePlace.STARS, "Under the stars. Just us.", "under a clear night sky"),
                            scene(List.of(said("She sings, softly. It isn't her power you feel. It's just her."),
                                            her("If you take my power, I'll never sway anyone again. I'll just be a girl who sings. Is that enough?")),
                                    option("It's all I ever wanted to hear.", 4, "enough"),
                                    option("You'll finally know who really likes you.", 1, null),
                                    option("I'll have the voice that makes everyone obey.", -5, "betrayal"))),
                            "Under the stars she sang for you alone.")),
            Map.of(Ending.SEALED, List.of(her("Then this is my last song with it. Listen."), said("She sings, and holds out her hand. Whenever you're ready, she's ready to be sealed.")),
                    Ending.FRIENDS, List.of(her("I believe you. I'm just not ready to be quiet yet."), said("She hums to herself. You're still friends.")),
                    Ending.LEFT, List.of(her("You were just another audience after all."), said("{name} sings one last note, and she is gone.")),
                    Ending.INVERTED, List.of(her("Then sing with me. Forever."), said("Her voice turns to a roar that shakes the ground, and her eyes go dark."))),
            9, 0, -6, "betrayal");

    // =================================================================================================================
    // HANIEL: MIRROR IMAGE (docs/47)
    // =================================================================================================================

    public static final Story HANIEL = new Story("haniel", "Mirror Image",
            "She can become anyone she likes, so nobody has seen her own face in a very long time.",
            List.of(
                    new Chapter(1, "A Stranger Who Knows You", 10, List.of(
                            scene(List.of(said("An old woman you've never seen waves at you and calls you by name. Then her face shimmers, and it's {name}."),
                                            her("Got you! You should see your face."),
                                            her("I can be anyone, you know. Anyone at all.")),
                                    option("That was amazing. What do you really look like, though?", 2, "real", her("...Why would you want to know that?")),
                                    option("Do it again!", 1, null, said("She turns into a cat, then a knight, then back."), her("Easy.")),
                                    option("That's creepy. Don't do that.", -2, "creepy", her("Fine. I won't do it to you."), said("She doesn't smile."))),
                            new Go(RoutePlace.VILLAGE, "Let's go where there are lots of faces. I'll show you who I can be.", "a village"),
                            scene(List.of(said("For an hour, {name} is a farmer, a blacksmith, a child chasing a chicken. Nobody notices."),
                                            her("See? I fit in anywhere."),
                                            her("You still asked what I really look like.").when("real"),
                                            her("Nobody ever asks who I really am.").unless("real")),
                                    option("Which one of them was you?", 2, null, her("None of them. That's the point.")),
                                    option("You're good at this.", 1, null, her("The best.")),
                                    option("Stay as the pretty one. That face suits you better.", -2, "prettier", her("...They always say that.")))),
                            "She spent an hour being everyone in a village, and you looked for her."),
                    new Chapter(2, "The Mirror", 30, List.of(
                            scene(List.of(her("I don't have any mirrors. I don't like them."),
                                    her("But I want to try looking. Just once. Will you bring me something I can see myself in?"))),
                            new Bring("minecraft:glass", 2, "Something clear and shiny. I'll be brave.", "2 glass"),
                            scene(List.of(said("{name} holds the glass up. For a moment, the face in it isn't one of her disguises."),
                                            said("She lowers it quickly."),
                                            her("Did you see? Don't tell me what you saw.")),
                                    option("I won't tell. But I'm glad I saw.", 2, "glad", her("...You're glad?")),
                                    option("I didn't see anything.", 1, null, her("Good. Liar.")),
                                    option("I see why you hide it.", -1, null, said("The glass shatters in her hand.")))),
                            "She looked in the glass you brought her, just for a moment."),
                    new Chapter(3, "Camouflage", 50, List.of(
                            scene(List.of(said("You can't find {name} anywhere. Then a parrot on your shoulder laughs in her voice."),
                                    her("Take me somewhere wild. Where everything hides. I'll feel at home."))),
                            new Go(RoutePlace.JUNGLE, "Somewhere green and wild, where everything wears a disguise.", "a jungle"),
                            scene(List.of(said("Leaves, vines, a frog the colour of the bark. {name} sits on a branch, as herself."),
                                            her("My real face is plain. Ordinary. Nobody would look twice."),
                                            her("That's why I stopped wearing it.")),
                                    option("I'd look twice. I'd look a lot more than twice.", 3, "twice", her("...You can't say things like that.")),
                                    option("Ordinary isn't bad.", 1, null, her("It isn't good, either.")),
                                    option("Then keep the disguises. They're better.", -3, "keep", said("A snake slides away where she was sitting. She's gone.")))),
                            "In the jungle she told you why she stopped wearing her own face."),
                    new Chapter(4, "A Portrait", 70, List.of(
                            scene(List.of(her("I want something on my wall. Something that's mine and doesn't change."),
                                    her("Everything about me changes."))),
                            new Bring("minecraft:painting", 1, "Something to hang on the wall. A picture.", "a painting (craft one)"),
                            scene(List.of(said("You hang the painting together. It shows something strange and lopsided. {name} laughs."),
                                            her("It's ugly. I love it."),
                                            her("It's going to look exactly like this forever, isn't it?")),
                                    option("Like you, when you're yourself. I love that too.", 3, "love_that", her("...Stop it. I'll change into a bird and fly off.")),
                                    option("It'll be here whenever you come home.", 2, null, her("Home. Huh.")),
                                    option("Can you turn into it? That'd be funny.", -2, null, her("Sure. Whatever you like."), said("Her smile is someone else's.")))),
                            "You hung a painting on her wall that will never change."),
                    new Chapter(5, "Just Me", 90, List.of(
                            scene(List.of(her("I've been myself for three whole days. It's terrifying."),
                                    her("Take me somewhere beautiful. I want to stand in it as me."))),
                            new Go(RoutePlace.FLOWER_FIELD, "Somewhere beautiful. Where I'm not the prettiest thing.", "a field full of flowers"),
                            scene(List.of(said("{name} stands among the flowers in her own plain face, and doesn't change it."),
                                            her("If you take my power, I can never hide again. This face, forever. Is that really all right?")),
                                    option("It's the face I fell for.", 4, "fell_for"),
                                    option("You won't need to hide from anyone.", 1, null),
                                    option("Who cares about your face. I want to be anyone I like.", -5, "betrayal"))),
                            "Among the flowers she stayed herself, all afternoon.")),
            Map.of(Ending.SEALED, List.of(her("Then look at me. This is me."), said("{name} holds out her hand, her own hand. Whenever you're ready, she's ready to be sealed.")),
                    Ending.FRIENDS, List.of(her("I'm not brave enough yet. Give me a little longer as myself."), said("She keeps her own face. You're still friends.")),
                    Ending.LEFT, List.of(her("I'll be someone else now. Someone you've never met."), said("A stranger walks away from you through the flowers, and you never see {name} again.")),
                    Ending.INVERTED, List.of(her("You never wanted me. Just what I can do."), said("Her face shifts and shifts and won't stop, and her eyes go dark."))),
            9, 0, -6, "betrayal");

    // =================================================================================================================
    // METATRON: THE LAST LIGHT (docs/47)
    // =================================================================================================================

    public static final Story METATRON = new Story("metatron", "The Last Light",
            "She watches the world from high above, wings of light spread wide, and has never once come down to stand in it.",
            List.of(
                    new Chapter(1, "Watched", 10, List.of(
                            scene(List.of(said("A pillar of light lands beside you. {name} folds her shining wings and looks at you without blinking."),
                                            her("You have walked under me eleven times. You looked up seven of them."),
                                            her("Why?")),
                                    option("I wanted to know who was up there.", 2, "curious", her("Now you know. Is it what you expected?")),
                                    option("It's hard not to look at a light in the sky.", 1, null, her("True.")),
                                    option("I was checking if you'd shoot.", -2, "afraid", her("I could have. I didn't."))),
                            new Go(RoutePlace.NOON, "Show me the ground at its brightest. Noon. I want to see it from down here.", "outside at noon"),
                            scene(List.of(said("The sun is high. {name} stands in the grass, squinting, wings tucked tight."),
                                            her("It looks different from down here. Bigger."),
                                            her("I don't know where to put my feet.")),
                                    option("Anywhere you like. Walk with me.", 2, null, said("She takes one careful step, then another.")),
                                    option("You'll get used to it.", 1, null, her("Will I?")),
                                    option("You should go back up. It's safer.", -2, "go_back", her("Yes. It is."), said("Her wings open a little.")))),
                            "At noon she stood on the ground with you for the first time."),
                    new Chapter(2, "Lights That Aren't Mine", 30, List.of(
                            scene(List.of(her("Everything I touch, I light up. Or burn."),
                                    her("I want to see light that someone else made. Small light. Light that doesn't hurt."))),
                            new Bring("minecraft:torch", 8, "Small lights. Made by hand.", "8 torches"),
                            scene(List.of(said("You place the torches in a ring. {name} kneels in the middle, wings dimmed, watching the little flames."),
                                            her("They're so weak. Anything could put them out."),
                                            her("I like them.")),
                                    option("Small things can matter most.", 2, "small", her("...I'll remember that.")),
                                    option("I'll bring more whenever you want.", 1, null, her("All right.")),
                                    option("Yours are better. You could light the whole night.", -1, null, said("Her wings flare, and every torch goes out.")))),
                            "You made her a ring of small lights."),
                    new Chapter(3, "Where Light Doesn't Reach", 50, List.of(
                            scene(List.of(said("{name}'s wings are dimmer today. She doesn't look at you."),
                                    her("Take me somewhere dark. Somewhere my light doesn't reach. I want to know what that's like."))),
                            new Go(RoutePlace.UNDERGROUND, "Down. Deep down, where the sun never goes.", "deep underground"),
                            scene(List.of(said("Deep in the rock, her wings are the only light. She folds them away, and you sit in the dark together."),
                                            her("I've never been anywhere I couldn't see everything."),
                                            her("I can't see you. Are you still there?")),
                                    option("I'm right here. Take my hand.", 3, "hand", said("Her hand finds yours in the dark. It's shaking.")),
                                    option("Still here.", 1, null, her("...Good.")),
                                    option("Light up again. It's creepy down here.", -3, "light_up", said("Her wings blaze, and she won't look at you.")))),
                            "In the dark, where her light didn't reach, you held her hand."),
                    new Chapter(4, "A Place to Land", 70, List.of(
                            scene(List.of(her("I've never slept. I hover, and watch, and never land anywhere for long."),
                                    her("I think I'd like somewhere to land."))),
                            new Bring("minecraft:white_bed", 1, "Somewhere soft. To land. To stay.", "a white bed (craft one)"),
                            scene(List.of(said("{name} sits on the edge of the bed, then lies back slowly. Her wings fade to nothing."),
                                            her("It's strange. Everything is so heavy."),
                                            her("Will you stay until I fall asleep? I don't know how.")),
                                    option("I'll stay. All night.", 3, "stay", said("She falls asleep holding your sleeve.")),
                                    option("Close your eyes. It comes by itself.", 2, null, her("...Oh. It does.")),
                                    option("Don't you have to keep watch?", -2, null, said("She gets up again, and her wings come back.")))),
                            "She slept for the first time, in a bed you brought her."),
                    new Chapter(5, "First Light", 90, List.of(
                            scene(List.of(her("I want to see the sun rise. Not from above. From down here, with you."))),
                            new Go(RoutePlace.SUNRISE, "The sunrise. From the ground.", "outside at sunrise"),
                            scene(List.of(said("Dawn spreads over the land. {name}'s wings are dark, for once. The sun is the only light."),
                                            her("If you take my power, I won't fly anymore. I'll be down here, for good. Is that all right?")),
                                    option("Down here is where I am. Stay with me.", 4, "stay_down"),
                                    option("You'll never have to be alone up there again.", 1, null),
                                    option("I'd rather have those wings myself.", -5, "betrayal"))),
                            "You watched the sunrise from the ground, together.")),
            Map.of(Ending.SEALED, List.of(her("Then I'll stay. Down here. With you."), said("{name} holds out her hand. Whenever you're ready, she's ready to be sealed.")),
                    Ending.FRIENDS, List.of(her("Not yet. I still need to see the sky, some days."), said("She rises a little way, and stays close. You're still friends.")),
                    Ending.LEFT, List.of(her("I was right to stay up there."), said("A pillar of light rises into the sky, and {name} is gone.")),
                    Ending.INVERTED, List.of(said("Her wings turn black, and the light in them dies."))),
            9, 0, -6, "betrayal");

    // =================================================================================================================
    // RASIEL: THE UNWRITTEN PAGE (docs/47)
    // =================================================================================================================

    public static final Story RASIEL = new Story("rasiel", "The Unwritten Page",
            "Her book holds everything that has ever happened, so nothing has surprised her in years.",
            List.of(
                    new Chapter(1, "Already Read", 10, List.of(
                            scene(List.of(said("{name} looks up from a heavy book before you say a word."),
                                            her("You were going to say hello. Then something about the weather. I've read it."),
                                            her("Everyone is a page I've already read.")),
                                    option("Then I'll try to say something you haven't read yet.", 2, "try", her("...Good luck.")),
                                    option("Hello. Nice weather.", 1, null, her("See?"), said("But she's almost smiling.")),
                                    option("Read me something about me, then.", -2, "snoop", her("You wouldn't like it."))),
                            new Go(RoutePlace.WATERSIDE, "Take me to water. My book never gets the waves right.", "somewhere by the water"),
                            scene(List.of(said("Waves roll in and out. {name} watches each one, book closed in her lap."),
                                            her("Every wave is written down. But watching them isn't the same as reading them."),
                                            her("You still haven't said anything I haven't read.").when("try"),
                                            her("I don't know why I came out here.").unless("try")),
                                    option("Then let's just watch, and not read anything.", 2, null, her("...All right.")),
                                    option("The waves look different every time.", 1, null, her("They don't. But it's nice that you think so.")),
                                    option("Doesn't your book get boring?", -2, "boring", her("Yes. So do people.")))),
                            "You watched the waves with her, and she left her book closed."),
                    new Chapter(2, "A Blank Book", 30, List.of(
                            scene(List.of(her("My book is full. Everything that has happened, every word anyone has said."),
                                    her("I want a book that's empty. One I fill myself."))),
                            new Bring("minecraft:writable_book", 1, "A book with nothing in it yet.", "a book and quill (craft one)"),
                            scene(List.of(said("{name} opens the blank book and holds the quill over the first page for a long time."),
                                            her("I don't know what to write. I always know what comes next."),
                                            her("What should I write?")),
                                    option("Write today. Whatever happens next.", 2, "today", her("Whatever happens next...")),
                                    option("Write your name, to start.", 1, null, said("She writes it, carefully.")),
                                    option("Copy something out of your other book.", -1, null, said("She closes the blank book.")))),
                            "You gave her an empty book, and she wrote the first line."),
                    new Chapter(3, "The Rain She Didn't Read", 50, List.of(
                            scene(List.of(said("{name} is turning pages faster and faster."),
                                    her("Something's wrong. The weather. My book says it rains today, but I've never felt rain."),
                                    her("Will you stand in it with me?"))),
                            new Go(RoutePlace.RAIN, "Out in the rain. I want to feel it, not read it.", "out in the rain"),
                            scene(List.of(said("Rain soaks you both. {name} lets her book get wet, and laughs, surprised at herself."),
                                            her("It's cold! The book never said it was cold!"),
                                            her("Why didn't it say?")),
                                    option("Some things you can only know by living them.", 3, "living", her("...Yes. Yes, I think so.")),
                                    option("Maybe it's not that important.", 1, null, her("It's important to me.")),
                                    option("Your book's getting ruined, you know.", -3, "ruined", said("She hugs the book to her chest and hurries out of the rain.")))),
                            "In the rain, something surprised her for the first time in years."),
                    new Chapter(4, "Ink", 70, List.of(
                            scene(List.of(her("I've filled half my blank book. With us, mostly."),
                                    her("I'm running out of ink. I've never run out of anything."))),
                            new Bring("minecraft:ink_sac", 3, "Ink. So I can keep writing.", "3 ink sacs"),
                            scene(List.of(said("{name} writes a whole page while you watch. She doesn't let you read it."),
                                            her("I don't know how this book ends. Isn't that wonderful?"),
                                            her("Will you be in the rest of it?")),
                                    option("Every page, if you'll let me.", 3, "every_page", her("I'll let you.")),
                                    option("As long as you keep writing.", 2, null, her("Then I'll never stop.")),
                                    option("Just look it up in your other book.", -2, null, her("...I could."), said("She doesn't.")))),
                            "She wrote a page about you, and didn't let you read it."),
                    new Chapter(5, "The Last Line", 90, List.of(
                            scene(List.of(her("There's one page left in my blank book. I want to write it under the stars."))),
                            new Go(RoutePlace.STARS, "Under the stars. There are too many to ever write down.", "under a clear night sky"),
                            scene(List.of(said("The stars are out. {name} has both books in her lap: the full one, and her own."),
                                            her("If you take my power, my big book closes forever. I'll only know what I live. Is that enough?")),
                                    option("Let's live the rest and find out.", 4, "find_out"),
                                    option("You won't have to carry everything anymore.", 1, null),
                                    option("Can I keep your big book? I'd love to know everything.", -5, "betrayal"))),
                            "Under the stars she wrote the last line in her own book.")),
            Map.of(Ending.SEALED, List.of(her("Then I'll write the last line. And I don't know what comes after it."), said("She closes her own book and holds out her hand. Whenever you're ready, she's ready to be sealed.")),
                    Ending.FRIENDS, List.of(her("Not yet. I want to fill another blank book first."), said("She tucks her pen behind her ear. You're still friends.")),
                    Ending.LEFT, List.of(her("I should have known how this ended. I did know. I just didn't read it."), said("{name} closes her book, and she's gone.")),
                    Ending.INVERTED, List.of(her("I'll read you, then. Every page."), said("Her book turns black, and so do her eyes."))),
            9, 0, -6, "betrayal");

    static {
        ALL = List.of(SANDALPHON, ZADKIEL, CAMAEL, ZAFKIEL, RAPHAEL, GABRIEL, HANIEL, METATRON, RASIEL);
    }
}

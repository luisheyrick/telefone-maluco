package app.telefonemaluco.core;

import java.util.Random;

/** Frases malucas montadas na hora: quem + o quê + (às vezes) onde. */
final class Phrases {
    static final String[] WHO = {
        "UM GATO", "UM PINGUIM", "UMA VACA", "UM ROBÔ", "UM DINOSSAURO", "UMA AVÓ", "UM PIRATA", "UM ALIENÍGENA", "UM FANTASMA",
        "UMA SEREIA", "UM CACHORRO", "UM NINJA", "UM POLVO", "UMA GALINHA", "UM VAMPIRO", "UM ASTRONAUTA", "UM ABACAXI", "UM SAPO",
        "UM TUBARÃO", "UMA BRUXA", "UM REI", "UMA CAPIVARA", "UM UNICÓRNIO", "UM ESQUELETO", "UM PALHAÇO", "UMA TARTARUGA", "UM ELEFANTE",
        "UM PÃO DE QUEIJO", "UMA GIRAFA", "UM BONECO DE NEVE", "UM DRAGÃO", "UM JACARÉ", "UMA PRINCESA", "UM POMBO", "UM CACTO", "PAPAI NOEL"
    };
    static final String[] DOES = {
        "PILOTANDO UM FOGUETE", "TOCANDO GUITARRA", "COMENDO PIZZA", "ANDANDO DE SKATE", "TOMANDO BANHO", "JOGANDO FUTEBOL", "FAZENDO CHURRASCO",
        "FUGINDO DE UMA ABELHA", "LEVANTANDO PESO", "SURFANDO", "TIRANDO SELFIE", "PESCANDO UM SAPATO", "CORTANDO O CABELO", "DANÇANDO BALÉ",
        "DIRIGINDO UM ÔNIBUS", "ABRAÇANDO UMA ÁRVORE", "CHORANDO COM CEBOLA", "SOLTANDO PIPA", "PULANDO CORDA", "ESCOVANDO OS DENTES",
        "CARREGANDO UM SOFÁ", "ASSUSTANDO UM FANTASMA", "PRESO NO ELEVADOR", "VENDENDO SORVETE", "PINTANDO A PAREDE", "ROUBANDO UM BOLO",
        "SOPRANDO VELINHAS", "DE PATINS", "DORMINDO NA REDE", "LENDO JORNAL", "PASSEANDO COM UM CACHORRO", "NO DENTISTA",
        "PULANDO DE PARAQUEDAS", "LAVANDO A LOUÇA", "PROCURANDO OS ÓCULOS", "CASANDO COM UMA COXINHA"
    };
    static final String[] WHERE = {"NA LUA", "NA PRAIA", "NO CASTELO", "NO FUNDO DO MAR", "NA CHUVA", "NO DESERTO", "EM CIMA DE UM PRÉDIO", "NO VULCÃO", "NA NEVE", "NO CIRCO"};

    static String[] three(Random r) {
        String[] out = new String[3];
        int a = r.nextInt(WHO.length), b = r.nextInt(DOES.length);
        for (int i = 0; i < 3; i++) { // passos fixos garantem que as três sejam diferentes
            String does = DOES[(b + i * 7) % DOES.length];
            boolean place = r.nextInt(3) == 0 && !does.startsWith("NO ") && !does.contains(" NA ") && !does.contains(" NO ");
            out[i] = WHO[(a + i * 11) % WHO.length] + " " + does + (place ? " " + WHERE[r.nextInt(WHERE.length)] : "");
        }
        return out;
    }
}

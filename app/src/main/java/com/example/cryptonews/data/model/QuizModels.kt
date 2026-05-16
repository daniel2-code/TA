package com.example.cryptonews.data.model

data class QuizQuestion(
    val question: String,
    val options: List<String>,
    val correctAnswerIndex: Int
)

object QuizData {
    val questions = listOf(
        QuizQuestion(
            "Who created Bitcoin?",
            listOf("Satoshi Nakamoto", "Vitalik Buterin", "Elon Musk", "Charlie Lee"),
            0
        ),
        QuizQuestion(
            "What is the maximum supply of Bitcoin?",
            listOf("21 Million", "100 Million", "No Limit", "18 Million"),
            0
        ),
        QuizQuestion(
            "What consensus mechanism does Ethereum currently use?",
            listOf("Proof of Work", "Proof of Stake", "Proof of Authority", "Proof of History"),
            1
        ),
        QuizQuestion(
            "What does HODL stand for in the crypto community?",
            listOf("Hold On for Dear Life", "Hold On Daily", "Highly Optimized Digital Ledger", "Hold Only Digital Loans"),
            0
        ),
        QuizQuestion(
            "What is a 'Cold Wallet'?",
            listOf("A wallet stored on a computer", "An offline storage method", "A wallet with no funds", "A wallet kept in a low temperature-room"),
            1
        ),
        QuizQuestion(
            "What was 'The Merge' related to?",
            listOf("Bitcoin Fork", "Ethereum's transition to Proof of Stake", "Binance buying FTX", "Introduction of Tether"),
            1
        ),
        QuizQuestion(
            "Which cryptocurrency is often called 'Digital Silver'?",
            listOf("Cardano", "Ethereum", "Litecoin", "Ripple"),
            2
        ),
        QuizQuestion(
            "What is a stablecoin?",
            listOf("A coin that never goes up", "A coin pegged to a stable asset like USD", "A coin that stays in your wallet forever", "A coin with very low volume"),
            1
        ),
        QuizQuestion(
            "What does DeFi stand for?",
            listOf("Defined Finance", "Digital Finance", "Decentralized Finance", "Deep Finance"),
            2
        ),
        QuizQuestion(
            "What does NFT stand for?",
            listOf("New Financial Tool", "Non-Fungible Token", "Network File Transfer", "Next-Gen Fintech"),
            1
        ),
        QuizQuestion(
            "What is the process of creating new Bitcoin called?",
            listOf("Forging", "Staking", "Mining", "Minting"),
            2
        ),
        QuizQuestion(
            "What is a 'Private Key'?",
            listOf("Your login password", "A secret code to access and authorize transactions", "A public address to receive funds", "The serial number of your hardware wallet"),
            1
        ),
        QuizQuestion(
            "What is a 'Public Key' in crypto?",
            listOf("Your bank account number", "Your wallet address used to receive crypto", "A key shared with governments", "The hash of your password"),
            1
        ),
        QuizQuestion(
            "What is a 'Block' in a blockchain?",
            listOf("A person who blocks a transaction", "A collection of transaction data", "A piece of hardware", "A security firewall"),
            1
        ),
        QuizQuestion(
            "What is the 'Genesis Block'?",
            listOf("The last block of a chain", "The first block in a blockchain", "A block containing only fees", "A block with errors"),
            1
        ),
        QuizQuestion(
            "What is 'Gas' in the context of Ethereum?",
            listOf("Fuel for the data center", "The fee paid to execute a transaction", "The speed of the network", "A name for new coins"),
            1
        ),
        QuizQuestion(
            "What is Bitcoin 'Halving'?",
            listOf("Reducing the coin price by half", "A 50% drop in market cap", "Reducing block rewards for miners by 50%", "Splitting Bitcoin into two coins"),
            2
        ),
        QuizQuestion(
            "What is a 'Smart Contract'?",
            listOf("A contract signed on paper", "A self-executing contract with terms written in code", "A contract with AI", "An expensive legal agreement"),
            1
        ),
        QuizQuestion(
            "What is 'Double Spending'?",
            listOf("Paying for something twice", "The risk of digital currency being spent twice", "Earning twice the interest", "Buying two different coins"),
            1
        ),
        QuizQuestion(
            "What does DEX stand for?",
            listOf("Digital Exchange", "Decentralized Exchange", "Direct Electronic Exchange", "Data Exchange"),
            1
        )
    )
}

package de.example.riftkingextras.dyes.config

import de.example.riftkingextras.dyes.utils.calc.Visitor

data class VisitorData (
    val name : String,
    val rarity : Visitor,
    var visits : Int,
)

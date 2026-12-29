package com.emm.justchill.feature.transaction.split

import com.emm.justchill.core.domain.loan.namesTheReader
import com.emm.justchill.core.domain.loan.personKey
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.split.PersonShare
import com.emm.justchill.core.domain.split.SplitPerson

internal fun SplitSpendPage.Splitting.after(edit: SplitSpendIntent.SplitEdit): SplitSpendPage.Splitting = when (edit) {
    is SplitSpendIntent.NameTyped -> copy(typed = typed.renamed(edit.name))
    SplitSpendIntent.TypedPersonAdded -> addingTyped()
    is SplitSpendIntent.KnownPersonClicked -> if (takesPart(edit.name)) without(edit.name) else adding(edit.name)
    is SplitSpendIntent.PersonRemoved -> without(edit.name)
    is SplitSpendIntent.ShareClicked -> copy(personWithOpenShare = edit.name)
    is SplitSpendIntent.ShareTyped -> withOpenShareOf(edit.amount)
    SplitSpendIntent.EqualSharesClicked -> among(people.map { it.copy(customShare = null) })
}

private fun SplitSpendPage.Splitting.addingTyped(): SplitSpendPage.Splitting {
    val name: String = typed.name.trim()
    return when {
        name.isEmpty() -> this
        namesTheReader(name) -> copy(typed = typed.refusedAs(NameRefusal.IsTheReader))
        takesPart(name) -> copy(typed = typed.refusedAs(NameRefusal.AlreadyIn))
        else -> adding(knownPeople.find { personKey(it) == personKey(name) } ?: name)
    }
}

private fun SplitSpendPage.Splitting.adding(name: String): SplitSpendPage.Splitting =
    among(people + SplitPerson(name)).copy(typed = typed.renamed(""))

private fun SplitSpendPage.Splitting.without(name: String): SplitSpendPage.Splitting =
    among(people.filterNot { personKey(it.name) == personKey(name) }).copy(typed = typed.renamed(typed.name))

private fun SplitSpendPage.Splitting.withOpenShareOf(amount: Money): SplitSpendPage.Splitting {
    val open: PersonShare = openShare ?: return this
    val changed: List<SplitPerson> = people.map { person: SplitPerson ->
        val isTheOneTyped: Boolean = person.name == open.personName && amount != open.amount
        if (isTheOneTyped) person.copy(customShare = amount) else person
    }
    return among(changed).copy(personWithOpenShare = null)
}

private fun SplitSpendPage.Splitting.among(people: List<SplitPerson>): SplitSpendPage.Splitting =
    copy(people = people, saving = saving.answered())

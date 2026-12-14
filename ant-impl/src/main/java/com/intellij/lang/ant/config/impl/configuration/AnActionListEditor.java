/*
 * Copyright 2000-2009 JetBrains s.r.o.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.intellij.lang.ant.config.impl.configuration;

import consulo.apache.ant.impl.localize.ApacheAntImplLocalize;
import consulo.application.ApplicationManager;
import consulo.execution.localize.ExecutionLocalize;
import consulo.ide.impl.idea.ui.ReorderableListController;
import consulo.localize.LocalizeValue;
import consulo.ui.ex.awt.Messages;
import consulo.ui.ex.awt.ScrollingUtil;
import consulo.ui.ex.awt.UIUtil;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

public class AnActionListEditor<T> extends JPanel {
  private final Form<T> myForm = new Form<>();
  private final List<T> myRemoved = new ArrayList<>();
  private final List<T> myAdded = new ArrayList<>();

  public AnActionListEditor() {
    super(new BorderLayout());
    add(myForm.myWholePanel, BorderLayout.CENTER);
  }

  public void addAddAction(Supplier<T> newItemFactory) {
    ReorderableListController<T>.AddActionDescription description = myForm.getListActionsBuilder()
        .addAddAction(ApacheAntImplLocalize.addActionName().get(), newItemFactory, true);
    description.addPostHandler(myAdded::add);
    description.setShowText(true);
  }

  public void addRemoveButtonForAnt(Predicate<T> removeCondition, String actionName) {
    ReorderableListController<T>.RemoveActionDescription description = myForm.getListActionsBuilder().addRemoveAction(actionName);
    description.addPostHandler(list -> {
      for (T item : list) {
        if (!myAdded.remove(item)) {
          myRemoved.add(item);
        }
      }
    });
    description.setEnableCondition(removeCondition);
    description.setConfirmation(list -> {
      LocalizeValue message = list.size() == 1
        ? ApacheAntImplLocalize.deleteSelectedAntConfigurationConfirmationText()
        : ApacheAntImplLocalize.deleteSelectedAntConfigurationsConfirmationText();
      return Messages.showOkCancelDialog(
        description.getList(),
        message.get(),
        ExecutionLocalize.deleteConfirmationDialogTitle().get(),
        UIUtil.getQuestionIcon()
      ) == Messages.OK;
    });

    description.setShowText(true);
  }

  public T getSelectedItem() {
    return myForm.myList.getSelectedValue();
  }

  public void setSelection(T item) {
    myForm.select(item);
  }

  public JList getList() {
    return myForm.myList;
  }

  public List<T> getAdded() {
    return myAdded;
  }

  public List<T> getRemoved() {
    return myRemoved;
  }

  public void setItems(Collection<T> items) {
    DefaultListModel<T> model = myForm.getListModel();
    model.removeAllElements();
    for (T item : items) {
      model.addElement(item);
    }
    ScrollingUtil.ensureSelectionExists(getList());
  }

  public void updateItem(T item) {
    myForm.updateItem(item);
  }

  public void actionsBuilt() {
    if (ApplicationManager.getApplication() == null) return;
    myForm.createToolbar();
  }

  private static class Form<T> {
    private JComponent myWholePanel;
    private JPanel myActionsPlace;
    private JList<T> myList;
    private final ReorderableListToolbar<T> myListController;

    public Form() {
      myList.setModel(new DefaultListModel<>());
      myListController = new ReorderableListToolbar<>(myList);
    }

    public void createToolbar() {
      myActionsPlace.removeAll();
      myActionsPlace.setLayout(new BorderLayout());
      myActionsPlace.add(myListController.createActionToolbar(true).getComponent(), BorderLayout.CENTER);
    }

    public ReorderableListController<T> getListActionsBuilder() {
      return myListController;
    }

    private DefaultListModel<T> getListModel() {
      return (DefaultListModel<T>)myList.getModel();
    }

    public void select(T item) {
      if (item != null) {
        ScrollingUtil.selectItem(myList, item);
      }
      else {
        ScrollingUtil.ensureSelectionExists(myList);
      }
    }

    public void updateItem(T item) {
      DefaultListModel<T> model = getListModel();
      model.setElementAt(item, model.indexOf(item));
    }
  }
}

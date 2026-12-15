package com.soft.common.model.ctf;

import java.util.List;

/**
 * @auther cyx
 *  
 * @date 2025/4/22 10:34
 **/
public interface MenuTree<T extends MenuTree<T>> {
    String getId();

    String getParentId();

    List<T> getChildren();
}
